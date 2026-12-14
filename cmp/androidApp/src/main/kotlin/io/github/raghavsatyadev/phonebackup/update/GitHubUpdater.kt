package io.github.raghavsatyadev.phonebackup.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import io.github.raghavsatyadev.phonebackup.BuildConfig
import io.github.raghavsatyadev.phonebackup.shared.update.AppUpdater
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the update dialog shows; [Idle] shows nothing. */
sealed interface UpdateState {
  data object Idle : UpdateState

  data object Checking : UpdateState

  data object UpToDate : UpdateState

  data object Failed : UpdateState

  data class Available(val release: AppRelease) : UpdateState

  data class Downloading(val release: AppRelease, val progress: Float) : UpdateState

  data class Ready(val release: AppRelease, val apk: File) : UpdateState
}

/**
 * Self-update from GitHub Releases. Only created when BuildConfig.SELF_UPDATE_ENABLED is true, so
 * the Play build never checks, downloads or installs anything.
 */
class GitHubUpdater(private val context: Context) : AppUpdater {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val prefs = context.getSharedPreferences("self_update", Context.MODE_PRIVATE)
  private val mutableState = MutableStateFlow<UpdateState>(UpdateState.Idle)
  val state: StateFlow<UpdateState> = mutableState.asStateFlow()

  private var autoJob: Job? = null
  private var job: Job? = null
  private var autoChecked = false

  override val available = true

  /** The startup check: once per process and at most daily, silent unless there is an update. */
  fun autoCheck() {
    if (autoChecked) return
    autoChecked = true
    if (System.currentTimeMillis() - prefs.getLong(LAST_CHECK, 0L) in 0 until DAY_MS) return
    autoJob = scope.launch {
      val release = runCatchingUpdate { newerRelease() }.getOrElse { return@launch }
      prefs.edit().putLong(LAST_CHECK, System.currentTimeMillis()).apply()
      if (release != null && state.value == UpdateState.Idle) {
        mutableState.value = UpdateState.Available(release)
      }
    }
  }

  /** "Check for updates": always asks GitHub and always shows the answer. */
  override fun checkNow() {
    if (state.value != UpdateState.Idle) return
    autoJob?.cancel()
    mutableState.value = UpdateState.Checking
    job = scope.launch {
      mutableState.value =
        runCatchingUpdate { newerRelease() }
          .fold(
            onSuccess = { if (it == null) UpdateState.UpToDate else UpdateState.Available(it) },
            onFailure = { UpdateState.Failed },
          )
    }
  }

  fun download(release: AppRelease) {
    mutableState.value = UpdateState.Downloading(release, 0f)
    job = scope.launch {
      runCatchingUpdate {
          GitHubReleases.download(release, File(context.cacheDir, "updates")) { progress ->
            // Reported from the IO thread; a late report must not undo Cancel.
            mutableState.update {
              if (it is UpdateState.Downloading) it.copy(progress = progress) else it
            }
          }
        }
        .fold(
          onSuccess = {
            mutableState.value = UpdateState.Ready(release, it)
            install(it)
          },
          onFailure = { mutableState.value = UpdateState.Failed },
        )
    }
  }

  /** Opens the system installer, or first the setting that lets this app use it. */
  fun install(apk: File) {
    runCatchingUpdate {
        val intent =
          if (context.packageManager.canRequestPackageInstalls()) {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, apk)
            Intent(Intent.ACTION_VIEW)
              .setDataAndType(uri, "application/vnd.android.package-archive")
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          } else {
            Intent(
              Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
              Uri.parse("package:${context.packageName}"),
            )
          }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }
      .onFailure { mutableState.value = UpdateState.Failed }
  }

  fun dismiss() {
    job?.cancel()
    mutableState.value = UpdateState.Idle
  }

  private suspend fun newerRelease(): AppRelease? =
    GitHubReleases.latest()?.takeIf {
      GitHubReleases.isNewer(it.version, BuildConfig.VERSION_NAME)
    }

  /** runCatching that lets cancellation through and logs the failure. */
  private inline fun <T> runCatchingUpdate(block: () -> T): Result<T> =
    try {
      Result.success(block())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("GitHubUpdater", "Update step failed", e)
      Result.failure(e)
    }

  private companion object {
    const val LAST_CHECK = "last_check"
    const val DAY_MS = 24 * 60 * 60 * 1000L
  }
}
