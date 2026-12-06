package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.runtime.Composable
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryClient
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.data.UploadException
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_copy_file
import io.github.raghavsatyadev.phonebackup.shared.resources.action_copy_image
import io.github.raghavsatyadev.phonebackup.shared.resources.action_share
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_content_copy
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_folder
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_share
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.readRawBytes
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** What the viewer can do with the photo on screen. [overflow] ones go in the More menu. */
enum class PhotoAction(val icon: DrawableResource, val label: StringResource, val overflow: Boolean = false) {
  Share(Res.drawable.ic_share, Res.string.action_share),
  CopyImage(Res.drawable.ic_content_copy, Res.string.action_copy_image),
  CopyFile(Res.drawable.ic_folder, Res.string.action_copy_file, overflow = true),
}

/** Platform side of [PhotoAction]: the share sheet and clipboard. */
interface PhotoActions {
  /** The actions offered for [photo] on this platform, in top-bar order. */
  fun available(photo: GalleryPhoto): List<PhotoAction>

  /** Runs [action]; returns a message to show when the platform shows none itself. Throws on failure. */
  suspend fun run(action: PhotoAction, photo: GalleryPhoto, files: OriginalFiles): StringResource?
}

/** Android: share sheet and clipboard. Desktop: AWT clipboard. */
@Composable expect fun rememberPhotoActions(): PhotoActions

/** Downloads a photo from the PC through the authed image client (the sample PC in sample mode). */
class OriginalFiles(private val http: HttpClient, private val config: ServerConfig) {
  /** Streams the original file into [block]. */
  suspend fun <T> original(photo: GalleryPhoto, block: suspend (ByteReadChannel) -> T): T =
    http.prepareGet(GalleryClient.fileUrl(config, photo.id)).execute { res ->
      if (!res.status.isSuccess()) throw UploadException("HTTP ${res.status.value}")
      block(res.bodyAsChannel())
    }

  /** The large JPEG preview the server makes, for formats the platform can't decode (HEIC). */
  suspend fun preview(photo: GalleryPhoto): ByteArray =
    http.prepareGet(GalleryClient.thumbUrl(config, photo.id, large = true)).execute { res ->
      if (!res.status.isSuccess()) throw UploadException("HTTP ${res.status.value}")
      res.readRawBytes()
    }
}

/** A file name safe to create in a share folder. */
fun GalleryPhoto.safeFileName(): String =
  fileName.substringAfterLast('/').substringAfterLast('\\').replace(Regex("[:*?\"<>|]"), "_").ifBlank { "photo.jpg" }

/** MIME type from the file extension, for the share sheet. */
fun GalleryPhoto.mimeType(): String =
  when (fileName.substringAfterLast('.', "").lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "heic" -> "image/heic"
    "heif" -> "image/heif"
    "bmp" -> "image/bmp"
    "mp4", "m4v" -> "video/mp4"
    "mov" -> "video/quicktime"
    "3gp" -> "video/3gpp"
    "mkv" -> "video/x-matroska"
    "webm" -> "video/webm"
    else -> if (isVideo) "video/*" else "image/*"
  }
