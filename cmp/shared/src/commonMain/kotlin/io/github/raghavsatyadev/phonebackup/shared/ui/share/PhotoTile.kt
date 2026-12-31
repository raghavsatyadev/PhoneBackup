@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyRingProgress
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.flySource
import io.github.raghavsatyadev.phonebackup.shared.model.DateSource
import io.github.raghavsatyadev.phonebackup.shared.model.PhotoItem
import io.github.raghavsatyadev.phonebackup.shared.model.UploadStatus
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.edit_date
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_close
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_cloud_upload
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_error
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_event
import io.github.raghavsatyadev.phonebackup.shared.resources.remove_photo_named
import io.github.raghavsatyadev.phonebackup.shared.resources.source_exif
import io.github.raghavsatyadev.phonebackup.shared.resources.source_filename
import io.github.raghavsatyadev.phonebackup.shared.resources.source_filetime
import io.github.raghavsatyadev.phonebackup.shared.resources.source_manual
import io.github.raghavsatyadev.phonebackup.shared.resources.source_mediastore
import io.github.raghavsatyadev.phonebackup.shared.resources.source_unknown
import io.github.raghavsatyadev.phonebackup.shared.resources.status_done
import io.github.raghavsatyadev.phonebackup.shared.resources.status_failed_short
import io.github.raghavsatyadev.phonebackup.shared.resources.status_skipped
import io.github.raghavsatyadev.phonebackup.shared.resources.status_uploading
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.animationsEnabled
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal const val ALBUM_FLY_TARGET_KEY = "share_album_target"

internal fun photoFlySourceKey(id: String): String = "share_photo_source:$id"

/**
 * Non-interactive flying thumbnail token drawn above [ShareContent] by [FlyToTargetHost] when a
 * photo completes upload. Built strictly from [Box] primitives so it never intercepts taps.
 */
@Composable
internal fun FlyingPhotoToken(photo: PhotoItem) {
  val scheme = MaterialTheme.colorScheme
  val tokenShape = RoundedCornerShape(14.dp)
  val emeraldBrush = Brush.linearGradient(EnergyHue.Emerald.fill())
  Box(Modifier.size(52.dp)) {
    Box(
      Modifier.fillMaxSize()
        .clip(tokenShape)
        .background(scheme.surfaceContainerHigh, tokenShape)
        .border(2.dp, emeraldBrush, tokenShape)
    ) {
      AsyncImage(
        model = photo.path,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Box(
      Modifier.align(Alignment.BottomEnd)
        .size(20.dp)
        .background(emeraldBrush, CircleShape)
        .border(1.5.dp, scheme.background, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painterResource(Res.drawable.ic_check),
        contentDescription = null,
        tint = Color(0xFF07130D),
        modifier = Modifier.size(12.dp),
      )
    }
  }
}

/**
 * One shared photo as a Borealis glass grid tile: the photo fills a square, luminous status badge
 * and remove orb sit on top, and the editable date caption sits below.
 */
@Composable
fun PhotoTile(
  photo: PhotoItem,
  progress: Float,
  onEditDate: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val editable = !photo.isFinished && photo.status != UploadStatus.Uploading
  val motionOn = animationsEnabled()
  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    hue = if (photo.status == UploadStatus.Failed) EnergyHue.Coral else null,
    glow = { if (photo.status == UploadStatus.Failed) 0.45f else 0f },
  ) {
    Column(Modifier.fillMaxWidth()) {
      Box(Modifier.fillMaxWidth().aspectRatio(1f).flySource(photoFlySourceKey(photo.id))) {
        Preview(photo)
        if (photo.status == UploadStatus.Uploading) {
          val smoothProgress by
            animateFloatAsState(
              targetValue = progress.coerceIn(0f, 1f),
              animationSpec = AppMotion.effectsOrSnap(motionOn),
              label = "tileProgress",
            )
          Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)),
            contentAlignment = Alignment.Center,
          ) {
            EnergyRingProgress(progress = { smoothProgress }, hue = EnergyHue.Aqua, size = 56.dp)
          }
        }
        StatusPill(photo.status, Modifier.align(Alignment.TopStart).padding(8.dp))
        if (editable) {
          val removeLabel = stringResource(Res.string.remove_photo_named, photo.fileName)
          IconTooltip(removeLabel, Modifier.align(Alignment.TopEnd).padding(4.dp)) {
            EnergyIconButton(onClick = onRemove, hue = EnergyHue.Coral) {
              Icon(painterResource(Res.drawable.ic_close), removeLabel)
            }
          }
        }
      }
      DateCaption(photo, editable, onEditDate)
      if (photo.status == UploadStatus.Failed && !photo.error.isNullOrBlank()) {
        Text(
          photo.error,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        )
      }
    }
  }
}

@Preview(name = "Photo Tile Uploading - Light", showBackground = true)
@Composable
private fun PhotoTileUploadingLightPreview() {
  PreviewTheme(dark = false) {
    PhotoTile(
      photo =
        PhotoItem(
          id = "1",
          fileName = "IMG_20261108_194200.jpg",
          path = "sample/1.jpg",
          sizeBytes = 2_400_000,
          takenAt = LocalDateTime(2026, 11, 8, 19, 42),
          dateSource = DateSource.Exif,
          status = UploadStatus.Uploading,
        ),
      progress = 0.64f,
      onEditDate = {},
      onRemove = {},
      modifier = Modifier.width(180.dp).padding(8.dp),
    )
  }
}

@Preview(
  name = "Photo Tile Done - Dark",
  showBackground = true,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhotoTileDoneDarkPreview() {
  PreviewTheme(dark = true) {
    PhotoTile(
      photo =
        PhotoItem(
          id = "2",
          fileName = "IMG_20261108_194512.jpg",
          path = "sample/2.jpg",
          sizeBytes = 3_100_000,
          takenAt = LocalDateTime(2026, 11, 8, 19, 45),
          dateSource = DateSource.Manual,
          status = UploadStatus.Done,
        ),
      progress = 1f,
      onEditDate = {},
      onRemove = {},
      modifier = Modifier.width(180.dp).padding(8.dp),
    )
  }
}

@Composable
private fun Preview(photo: PhotoItem) {
  if (photo.isFinished) {
    Box(
      Modifier.fillMaxSize().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        Modifier.size(84.dp)
          .background(
            Brush.linearGradient(EnergyHue.Emerald.fill()),
            MaterialShapes.Cookie9Sided.toShape(),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painterResource(Res.drawable.ic_check),
          contentDescription = photo.fileName,
          tint = Color(0xFF07130D),
          modifier = Modifier.size(38.dp),
        )
      }
    }
  } else {
    AsyncImage(
      model = photo.path,
      contentDescription = photo.fileName,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
private fun DateCaption(photo: PhotoItem, editable: Boolean, onEditDate: () -> Unit) {
  val color =
    if (photo.dateSource == DateSource.Unknown) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.onSurfaceVariant
  val edit = stringResource(Res.string.edit_date)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier =
      Modifier.fillMaxWidth()
        .then(
          if (editable) Modifier.clickable(onClickLabel = edit, onClick = onEditDate) else Modifier
        )
        .heightIn(min = 48.dp)
        .padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    Icon(
      painterResource(Res.drawable.ic_event),
      null,
      tint = color,
      modifier = Modifier.size(16.dp),
    )
    Column {
      Text(
        photo.takenAt.display(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        stringResource(photo.dateSource.label()),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private data class PillStyle(
  val text: StringResource,
  val icon: DrawableResource,
  val hue: EnergyHue,
)

/** Shown only once something has happened; a photo waiting to upload needs no label. */
@Composable
private fun StatusPill(status: UploadStatus, modifier: Modifier) {
  val style =
    when (status) {
      UploadStatus.Pending -> return
      UploadStatus.Uploading ->
        PillStyle(Res.string.status_uploading, Res.drawable.ic_cloud_upload, EnergyHue.Aqua)
      UploadStatus.Done ->
        PillStyle(Res.string.status_done, Res.drawable.ic_check_circle, EnergyHue.Emerald)
      UploadStatus.Skipped ->
        PillStyle(Res.string.status_skipped, Res.drawable.ic_check_circle, EnergyHue.Gold)
      UploadStatus.Failed ->
        PillStyle(Res.string.status_failed_short, Res.drawable.ic_error, EnergyHue.Coral)
    }
  EnergyBadge(hue = style.hue, modifier = modifier) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(painterResource(style.icon), null, modifier = Modifier.size(14.dp))
      Text(stringResource(style.text), style = MaterialTheme.typography.labelMedium)
    }
  }
}

private fun DateSource.label(): StringResource =
  when (this) {
    DateSource.Exif -> Res.string.source_exif
    DateSource.MediaStore -> Res.string.source_mediastore
    DateSource.FileName -> Res.string.source_filename
    DateSource.FileTime -> Res.string.source_filetime
    DateSource.Manual -> Res.string.source_manual
    DateSource.Unknown -> Res.string.source_unknown
  }
