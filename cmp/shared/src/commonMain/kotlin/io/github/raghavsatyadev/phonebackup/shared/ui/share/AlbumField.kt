package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.album_label
import io.github.raghavsatyadev.phonebackup.shared.resources.album_new
import io.github.raghavsatyadev.phonebackup.shared.resources.album_placeholder
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_chevron_right
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_folder
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Album name: pick one of the PC's existing albums from the menu, or type a new name (the PC
 * creates the folder on the first upload).
 */
@Composable
fun AlbumField(
  value: String,
  albums: ImmutableList<String>,
  enabled: Boolean,
  onChange: (String) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val typed = value.trim()
  val matches =
    remember(typed, albums) {
      if (typed.isEmpty()) albums
      else
        albums.filter {
          it.contains(typed, ignoreCase = true) && !it.equals(typed, ignoreCase = true)
        }
    }
  val isNew =
    typed.isNotEmpty() && albums.isNotEmpty() && albums.none { it.equals(typed, ignoreCase = true) }
  val showMenu = expanded && enabled && matches.isNotEmpty()

  Box(Modifier.fillMaxWidth()) {
    EnergyTextField(
      value = value,
      onValueChange = {
        onChange(it)
        expanded = true
      },
      label = stringResource(Res.string.album_label),
      placeholder = stringResource(Res.string.album_placeholder),
      leadingIcon = { Icon(painterResource(Res.drawable.ic_folder), null, Modifier.size(18.dp)) },
      trailingIcon =
        if (albums.isNotEmpty()) {
          {
            EnergyIconButton(
              onClick = { expanded = !expanded },
              enabled = enabled,
              hue = EnergyHue.Aqua,
            ) {
              Icon(painterResource(Res.drawable.ic_chevron_right), null, Modifier.size(18.dp))
            }
          }
        } else null,
      supportingText = if (isNew) stringResource(Res.string.album_new, typed) else null,
      singleLine = true,
      enabled = enabled,
      modifier = Modifier.fillMaxWidth(),
    )
    DropdownMenu(expanded = showMenu, onDismissRequest = { expanded = false }) {
      matches.forEach { album ->
        DropdownMenuItem(
          text = { Text(album) },
          leadingIcon = {
            Icon(painterResource(Res.drawable.ic_folder), null, Modifier.size(18.dp))
          },
          onClick = {
            onChange(album)
            expanded = false
          },
        )
      }
    }
  }
}
