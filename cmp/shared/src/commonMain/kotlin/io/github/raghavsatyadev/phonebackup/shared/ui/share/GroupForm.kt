package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.phonebackup.shared.model.isFinished
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_add_more
import io.github.raghavsatyadev.phonebackup.shared.resources.action_add_tag
import io.github.raghavsatyadev.phonebackup.shared.resources.action_set_date_all
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_add_photo_alternate
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_close
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_event
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_sell
import io.github.raghavsatyadev.phonebackup.shared.resources.photo_count
import io.github.raghavsatyadev.phonebackup.shared.resources.remove_tag
import io.github.raghavsatyadev.phonebackup.shared.resources.tags_label
import io.github.raghavsatyadev.phonebackup.shared.resources.tags_placeholder
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Album, tags and group actions for the photos being shared. */
@Composable
fun GroupForm(state: ShareUiState, onEvent: (ShareEvent) -> Unit, onPickPhotos: () -> Unit) {
  val locked = state.isUploading
  GlassPanel(shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      AlbumField(state.album, state.albums, enabled = !locked) {
        onEvent(ShareEvent.AlbumChanged(it))
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EnergyTextField(
          value = state.tagInput,
          onValueChange = { onEvent(ShareEvent.TagInputChanged(it)) },
          label = stringResource(Res.string.tags_label),
          placeholder = stringResource(Res.string.tags_placeholder),
          leadingIcon = { Icon(painterResource(Res.drawable.ic_sell), null, Modifier.size(18.dp)) },
          singleLine = true,
          enabled = !locked,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { onEvent(ShareEvent.AddTag) }),
          modifier = Modifier.weight(1f),
        )
        EnergySecondaryButton(
          onClick = { onEvent(ShareEvent.AddTag) },
          enabled = !locked && state.tagInput.isNotBlank(),
        ) {
          Text(stringResource(Res.string.action_add_tag))
        }
      }
      if (state.tags.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          state.tags.forEach { tag ->
            val remove = stringResource(Res.string.remove_tag, tag)
            EnergyChip(
              selected = false,
              onClick = { onEvent(ShareEvent.RemoveTag(tag)) },
              enabled = !locked,
              hue = EnergyHue.Aqua,
              label = { Text(tag, Modifier.clearAndSetSemantics {}) },
              trailingIcon = {
                Icon(painterResource(Res.drawable.ic_close), null, Modifier.size(16.dp))
              },
              modifier = Modifier.semantics { contentDescription = remove },
            )
          }
        }
      }
      Text(
        pluralStringResource(Res.plurals.photo_count, state.photos.size, state.photos.size),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TonalAction(
          Res.drawable.ic_add_photo_alternate,
          Res.string.action_add_more,
          enabled = !locked,
          onClick = onPickPhotos,
        )
        TonalAction(
          Res.drawable.ic_event,
          Res.string.action_set_date_all,
          enabled = !locked && state.photos.any { !it.isFinished },
          onClick = { onEvent(ShareEvent.EditDate(DateTarget.All)) },
        )
      }
    }
  }
}

@Composable
private fun TonalAction(
  icon: DrawableResource,
  label: org.jetbrains.compose.resources.StringResource,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  EnergySecondaryButton(onClick = onClick, enabled = enabled) {
    Icon(painterResource(icon), null, Modifier.size(18.dp))
    Spacer(Modifier.width(6.dp))
    Text(stringResource(label))
  }
}
