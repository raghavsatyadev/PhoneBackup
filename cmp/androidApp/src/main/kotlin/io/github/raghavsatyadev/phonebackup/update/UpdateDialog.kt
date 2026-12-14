package io.github.raghavsatyadev.phonebackup.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.phonebackup.BuildConfig
import io.github.raghavsatyadev.phonebackup.R
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import java.io.File

/** The updater's dialog, over whatever screen is showing. */
@Composable
fun UpdateDialog(updater: GitHubUpdater) {
  val state by updater.state.collectAsStateWithLifecycle()
  UpdateDialogContent(
    state = state,
    currentVersion = BuildConfig.VERSION_NAME,
    onDownload = updater::download,
    onInstall = updater::install,
    onRetry = {
      updater.dismiss()
      updater.checkNow()
    },
    onDismiss = updater::dismiss,
  )
}

@Composable
private fun Action(label: Int, onClick: () -> Unit) {
  TextButton(onClick = onClick) { Text(stringResource(label)) }
}

@Composable
private fun UpdateDialogContent(
  state: UpdateState,
  currentVersion: String,
  onDownload: (AppRelease) -> Unit,
  onInstall: (File) -> Unit,
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (state == UpdateState.Idle) return
  val title =
    when (state) {
      UpdateState.Idle,
      UpdateState.Checking -> R.string.update_checking
      UpdateState.UpToDate -> R.string.update_current_title
      UpdateState.Failed -> R.string.update_failed_title
      is UpdateState.Available -> R.string.update_available_title
      is UpdateState.Downloading -> R.string.update_downloading_title
      is UpdateState.Ready -> R.string.update_ready_title
    }
  AlertDialog(
    // A tap outside must not throw away a running download.
    onDismissRequest = { if (state !is UpdateState.Downloading) onDismiss() },
    title = { Text(stringResource(title)) },
    text = {
      Column {
        when (state) {
          UpdateState.Idle -> Unit
          UpdateState.Checking -> LinearProgressIndicator(Modifier.fillMaxWidth())
          UpdateState.UpToDate ->
            Text(stringResource(R.string.update_current_text, currentVersion))
          UpdateState.Failed -> Text(stringResource(R.string.update_failed_text))
          is UpdateState.Available ->
            Text(
              stringResource(
                R.string.update_available_text,
                state.release.version,
                currentVersion,
              )
            )
          is UpdateState.Downloading ->
            LinearProgressIndicator(
              progress = { state.progress },
              modifier = Modifier.fillMaxWidth(),
            )
          is UpdateState.Ready ->
            Text(stringResource(R.string.update_ready_text, state.release.version))
        }
      }
    },
    confirmButton = {
      when (state) {
        UpdateState.UpToDate -> Action(R.string.update_ok, onDismiss)
        UpdateState.Failed -> Action(R.string.update_retry, onRetry)
        is UpdateState.Available -> Action(R.string.update_download) { onDownload(state.release) }
        is UpdateState.Ready -> Action(R.string.update_install) { onInstall(state.apk) }
        else -> Unit
      }
    },
    dismissButton = {
      when (state) {
        UpdateState.Checking,
        is UpdateState.Downloading -> Action(R.string.update_cancel, onDismiss)
        UpdateState.Failed,
        is UpdateState.Available,
        is UpdateState.Ready -> Action(R.string.update_later, onDismiss)
        else -> Unit
      }
    },
  )
}

@Preview(name = "Update available - Light")
@Composable
private fun UpdateAvailableLightPreview() {
  AppTheme(dark = false) {
    UpdateDialogContent(
      state = UpdateState.Available(AppRelease("1.2.0", "", 0)),
      currentVersion = "1.1.1",
      onDownload = {},
      onInstall = {},
      onRetry = {},
      onDismiss = {},
    )
  }
}

@Preview(name = "Update downloading - Dark")
@Composable
private fun UpdateDownloadingDarkPreview() {
  AppTheme(dark = true) {
    UpdateDialogContent(
      state = UpdateState.Downloading(AppRelease("1.2.0", "", 0), 0.4f),
      currentVersion = "1.1.1",
      onDownload = {},
      onInstall = {},
      onRetry = {},
      onDismiss = {},
    )
  }
}
