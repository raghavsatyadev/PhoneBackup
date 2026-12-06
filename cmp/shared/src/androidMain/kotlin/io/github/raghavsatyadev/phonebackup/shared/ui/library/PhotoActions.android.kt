package io.github.raghavsatyadev.phonebackup.shared.ui.library

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.photo_copied_image
import io.ktor.utils.io.jvm.javaio.toInputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource

@Composable
actual fun rememberPhotoActions(): PhotoActions {
  val context = LocalContext.current
  return remember(context) { AndroidPhotoActions(context) }
}

/** Downloads the photo into cacheDir/shared and hands a FileProvider URI to the share sheet or clipboard. */
private class AndroidPhotoActions(private val context: Context) : PhotoActions {
  override fun available(photo: GalleryPhoto): List<PhotoAction> =
    if (photo.isVideo) listOf(PhotoAction.Share) else listOf(PhotoAction.Share, PhotoAction.CopyImage)

  override suspend fun run(action: PhotoAction, photo: GalleryPhoto, files: OriginalFiles): StringResource? {
    val uri = download(photo, files)
    return when (action) {
      PhotoAction.Share -> {
        val send =
          Intent(Intent.ACTION_SEND).apply {
            type = photo.mimeType()
            putExtra(Intent.EXTRA_STREAM, uri)
            // The chooser reads ClipData for its preview and the read grant.
            clipData = ClipData.newRawUri(photo.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        val chooser = Intent.createChooser(send, null)
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        null
      }
      PhotoAction.CopyImage, PhotoAction.CopyFile -> {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, photo.fileName, uri))
        // Android 13+ shows its own "Copied" confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Res.string.photo_copied_image else null
      }
    }
  }

  private suspend fun download(photo: GalleryPhoto, files: OriginalFiles): Uri =
    withContext(Dispatchers.IO) {
      // One photo at a time: the last shared or copied file stays until the next one.
      val dir = File(context.cacheDir, "shared").apply { deleteRecursively(); mkdirs() }
      val file = File(dir, photo.safeFileName())
      files.original(photo) { channel -> channel.toInputStream().use { input -> file.outputStream().use { input.copyTo(it) } } }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
