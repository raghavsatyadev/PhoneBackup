package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.photo_copied_file
import io.github.raghavsatyadev.phonebackup.shared.resources.photo_copied_image
import io.ktor.utils.io.jvm.javaio.toInputStream
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.skia.Image as SkiaImage

@Composable actual fun rememberPhotoActions(): PhotoActions = DesktopPhotoActions

/**
 * Desktop: the image itself (pastes into WhatsApp Web, Slack, Paint) or the file (pastes into
 * Explorer or a mail). No Share: the Windows share sheet needs WinRT's DataTransferManager on
 * the window handle, which the JVM can't reach without native glue.
 */
private object DesktopPhotoActions : PhotoActions {
  override fun available(photo: GalleryPhoto): List<PhotoAction> =
    if (photo.isVideo) listOf(PhotoAction.CopyFile) else listOf(PhotoAction.CopyImage, PhotoAction.CopyFile)

  override suspend fun run(action: PhotoAction, photo: GalleryPhoto, files: OriginalFiles): StringResource? =
    withContext(Dispatchers.IO) {
      val clipboard = Toolkit.getDefaultToolkit().systemClipboard
      when (action) {
        PhotoAction.CopyImage, PhotoAction.Share -> {
          val bytes = files.original(photo) { channel -> channel.toInputStream().use { it.readBytes() } }
          val image = decode(bytes) ?: decode(files.preview(photo)) ?: error("Can't read this image")
          clipboard.setContents(ImageSelection(image), null)
          Res.string.photo_copied_image
        }
        PhotoAction.CopyFile -> {
          val dir = File(System.getProperty("java.io.tmpdir"), "PhoneBackup-share").apply { deleteRecursively(); mkdirs() }
          val file = File(dir, photo.safeFileName())
          files.original(photo) { channel -> channel.toInputStream().use { input -> file.outputStream().use { input.copyTo(it) } } }
          clipboard.setContents(FileSelection(listOf(file)), null)
          Res.string.photo_copied_file
        }
      }
    }

  /** Skia decodes upright (EXIF orientation applied); null for formats it can't read, like HEIC. */
  private fun decode(bytes: ByteArray): BufferedImage? =
    runCatching {
        val awt = SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap().toAwtImage()
        // Opaque RGB: an alpha image pastes with a black background in some Windows apps.
        BufferedImage(awt.width, awt.height, BufferedImage.TYPE_INT_RGB).apply {
          createGraphics().run {
            drawImage(awt, 0, 0, java.awt.Color.WHITE, null)
            dispose()
          }
        }
      }
      .getOrNull()
}

private class ImageSelection(private val image: Image) : Transferable {
  override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)

  override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.imageFlavor

  override fun getTransferData(flavor: DataFlavor): Any =
    if (flavor == DataFlavor.imageFlavor) image else throw UnsupportedFlavorException(flavor)
}

private class FileSelection(private val files: List<File>) : Transferable {
  override fun getTransferDataFlavors() = arrayOf(DataFlavor.javaFileListFlavor)

  override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.javaFileListFlavor

  override fun getTransferData(flavor: DataFlavor): Any =
    if (flavor == DataFlavor.javaFileListFlavor) files else throw UnsupportedFlavorException(flavor)
}
