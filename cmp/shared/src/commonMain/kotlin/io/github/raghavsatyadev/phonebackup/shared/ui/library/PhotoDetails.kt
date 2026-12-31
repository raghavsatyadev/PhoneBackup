@file:OptIn(ExperimentalLayoutApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPerson
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPhoto
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ai_tags
import io.github.raghavsatyadev.phonebackup.shared.resources.best_shot
import io.github.raghavsatyadev.phonebackup.shared.resources.person_unnamed
import io.github.raghavsatyadev.phonebackup.shared.resources.similar_shots
import io.github.raghavsatyadev.phonebackup.shared.resources.text_in_photo
import io.github.raghavsatyadev.phonebackup.shared.resources.video
import io.github.raghavsatyadev.phonebackup.shared.resources.view_people
import io.github.raghavsatyadev.phonebackup.shared.resources.your_tags
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewViewerPair
import org.jetbrains.compose.resources.stringResource

/** Date, place, caption, tags and similar shots of one photo. */
@Composable
internal fun PhotoDetails(
  state: LibraryUiState,
  photo: GalleryPhoto,
  viewer: ViewerState,
  onEvent: (LibraryEvent) -> Unit,
  modifier: Modifier,
) {
  Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(formatTakenAt(photo.takenAt), style = MaterialTheme.typography.titleMedium)
    val where =
      listOf(photo.album, photo.category, photo.event).filter { it.isNotBlank() }.distinct()
    val kind = if (photo.isVideo) stringResource(Res.string.video) + " · " else ""
    Text(
      kind + where.joinToString(" · "),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (photo.caption.isNotBlank()) Text(photo.caption, style = MaterialTheme.typography.bodyLarge)
    val inPhoto = photo.people.mapNotNull { id -> state.people.firstOrNull { it.id == id } }
    PeopleSection(state.config, inPhoto) { p -> onEvent(LibraryEvent.OpenPerson(p.id, p.name)) }
    TagSection(stringResource(Res.string.your_tags), photo.tags, EnergyHue.Aqua) {
      onEvent(LibraryEvent.OpenTag(it))
    }
    TagSection(stringResource(Res.string.ai_tags), photo.aiTags, EnergyHue.Emerald) {
      onEvent(LibraryEvent.OpenTag(it))
    }
    if (photo.text.isNotBlank()) {
      EnergySectionHeader(title = stringResource(Res.string.text_in_photo), hue = EnergyHue.Aqua)
      Text(photo.text, style = MaterialTheme.typography.bodyMedium)
    }
    val similar = state.similarTo(photo.id)
    if (similar.size > 1) {
      EnergySectionHeader(
        title = stringResource(Res.string.similar_shots) + " (${similar.size})",
        hue = EnergyHue.Aqua,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(similar, key = { it.id }) { s ->
          val selected = s.id == photo.id
          Column {
            Thumb(
              state.config,
              s,
              Modifier.size(88.dp)
                .aspectRatio(1f)
                .then(
                  if (selected)
                    Modifier.border(
                      BorderStroke(3.dp, MaterialTheme.colorScheme.primary),
                      MaterialTheme.shapes.small,
                    )
                  else Modifier
                )
                .clickable(enabled = !selected || viewer.ids.size != similar.size) {
                  onEvent(LibraryEvent.OpenSimilar(s.id))
                },
            )
            if (s.isBest) {
              Text(
                stringResource(Res.string.best_shot),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@Preview(name = "Photo Details - Light", showBackground = true, widthDp = 380)
@Composable
private fun PhotoDetailsLightPreview() {
  val (state, viewer) = previewViewerPair()
  val photo = state.photos[viewer.index]
  PreviewTheme(dark = false) {
    PhotoDetails(state = state, photo = photo, viewer = viewer, onEvent = {}, modifier = Modifier)
  }
}

@Composable
private fun PeopleSection(
  config: ServerConfig,
  people: List<GalleryPerson>,
  onOpen: (GalleryPerson) -> Unit,
) {
  if (people.isEmpty()) return
  EnergySectionHeader(title = stringResource(Res.string.view_people), hue = EnergyHue.Gold)
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    people.forEach { person ->
      val label = person.name.ifBlank { stringResource(Res.string.person_unnamed) }
      GlassPanel(shape = CircleShape, hue = EnergyHue.Gold, glow = { 0.25f }) {
        Row(
          Modifier.clickable { onOpen(person) }
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FaceAvatar(
            config = config,
            faceId = person.face,
            contentDescription = label,
            modifier = Modifier.size(28.dp),
          )
          Text(label, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun TagSection(
  title: String,
  tags: List<String>,
  hue: EnergyHue,
  onOpen: (String) -> Unit,
) {
  if (tags.isEmpty()) return
  EnergySectionHeader(title = title, hue = hue)
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    tags.forEach { tag ->
      EnergyChip(selected = false, onClick = { onOpen(tag) }, hue = hue, label = { Text(tag) })
    }
  }
}
