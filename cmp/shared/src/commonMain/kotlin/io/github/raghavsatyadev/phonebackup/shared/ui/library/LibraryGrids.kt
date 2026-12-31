@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryClient
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.nav.bucketContainerKey
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.bucket_count
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_burst
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_play
import io.github.raghavsatyadev.phonebackup.shared.resources.video
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val PhotoTileShape = RoundedCornerShape(14.dp)

@Composable
internal fun BucketGrid(
  config: ServerConfig,
  buckets: List<Bucket>,
  visibility: AnimatedVisibilityScope,
  onOpen: (String) -> Unit,
) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 168.dp),
    contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 108.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(buckets, key = { it.name }) { b ->
      val interactionSource = remember { MutableInteractionSource() }
      val hovered by interactionSource.collectIsHoveredAsState()
      GlassPanel(
        shape = MaterialTheme.shapes.large,
        hue = if (hovered) EnergyHue.Emerald else null,
        glow = { if (hovered) 0.40f else 0f },
        modifier =
          Modifier.sharedContainer(bucketContainerKey(b.name), visibility)
            .hoverable(interactionSource),
      ) {
        Column(
          Modifier.fillMaxWidth()
            .clickable(
              interactionSource = interactionSource,
              indication = LocalIndication.current,
              role = Role.Button,
              onClick = { onOpen(b.name) },
            )
        ) {
          Thumb(
            config,
            b.cover,
            Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.large),
          )
          Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              b.name,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              pluralStringResource(Res.plurals.bucket_count, b.count, b.count),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun PhotoGrid(
  state: LibraryUiState,
  photos: List<GalleryPhoto>,
  onEvent: (LibraryEvent) -> Unit,
) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 124.dp),
    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 108.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(photos, key = { it.id }) { p ->
      val interactionSource = remember { MutableInteractionSource() }
      val hovered by interactionSource.collectIsHoveredAsState()
      val focused by interactionSource.collectIsFocusedAsState()
      val hoverScrim by
        animateColorAsState(
          targetValue =
            if (hovered || focused) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            else Color.Transparent,
          animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
          label = "photoHover",
        )
      Box(
        Modifier.aspectRatio(1f)
          .clip(PhotoTileShape)
          .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), PhotoTileShape)
          .then(
            if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, PhotoTileShape)
            else Modifier
          )
          .hoverable(interactionSource)
          .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.Button,
          ) {
            onEvent(LibraryEvent.Open(p.id))
          }
      ) {
        SharedThumb(state.config, p)
        Box(Modifier.fillMaxSize().background(hoverScrim))
        Row(
          Modifier.align(Alignment.TopEnd).padding(6.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (p.isVideo) {
            PhotoBadge {
              Icon(
                painterResource(Res.drawable.ic_play),
                stringResource(Res.string.video),
                Modifier.size(14.dp),
                tint = Color.White,
              )
            }
          }
          if (state.hideSimilar && p.groupSize > 1) {
            PhotoBadge {
              Icon(
                painterResource(Res.drawable.ic_burst),
                null,
                Modifier.size(14.dp),
                tint = Color.White,
              )
              Text(
                "${p.groupSize}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PhotoBadge(content: @Composable () -> Unit) {
  Row(
    Modifier.clip(MaterialTheme.shapes.small)
      .background(Color.Black.copy(alpha = 0.68f))
      .border(0.75.dp, Color.White.copy(alpha = 0.16f), MaterialTheme.shapes.small)
      .padding(horizontal = 6.dp, vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    content()
  }
}

/** A server preview: small and cropped for grids, large and whole for the viewer. */
@Composable
fun Thumb(
  config: ServerConfig,
  photo: GalleryPhoto,
  modifier: Modifier = Modifier,
  large: Boolean = false,
  onSize: (Size) -> Unit = {},
) {
  AsyncImage(
    model = GalleryClient.thumbUrl(config, photo.id, large),
    contentDescription = photo.caption.ifBlank { photo.fileName },
    contentScale = if (large) ContentScale.Fit else ContentScale.Crop,
    onSuccess = { onSize(it.painter.intrinsicSize) },
    modifier = modifier,
  )
}
