package io.github.raghavsatyadev.phonebackup.shared.ui.servers

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.data.ThemeMode
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_dark
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_light
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_system
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_title
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.rememberThemeRevealTrigger
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ThemeMode.label: StringResource
  get() =
    when (this) {
      ThemeMode.SYSTEM -> Res.string.theme_system
      ThemeMode.LIGHT -> Res.string.theme_light
      ThemeMode.DARK -> Res.string.theme_dark
    }

/**
 * "Theme" on the PC list: light, dark or follow the system, one row each. A pick that changes the
 * colours uncovers them with a circle from the picked row.
 */
@Composable
fun ThemeSection(selected: ThemeMode, onPick: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
  val systemDark = isSystemInDarkTheme()
  Column(modifier) {
    Text(
      stringResource(Res.string.theme_title),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
    Column(Modifier.selectableGroup()) {
      ThemeMode.entries.forEach { mode ->
        val reveal = rememberThemeRevealTrigger()
        ListItem(
          headlineContent = { Text(stringResource(mode.label)) },
          leadingContent = { RadioButton(selected = mode == selected, onClick = null) },
          modifier =
            Modifier.fillMaxWidth().then(reveal.modifier).selectable(selected = mode == selected, role = Role.RadioButton) {
              if (mode != selected) reveal.run(mode.isDark(systemDark)) { onPick(mode) }
            },
          colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
      }
    }
  }
}

@Preview
@Composable
private fun ThemeSectionLightPreview() {
  AppTheme(dark = false) {
    Surface {
      var mode by remember { mutableStateOf(ThemeMode.LIGHT) }
      ThemeSection(mode, { mode = it })
    }
  }
}

@Preview
@Composable
private fun ThemeSectionDarkPreview() {
  AppTheme(dark = true) {
    Surface {
      var mode by remember { mutableStateOf(ThemeMode.DARK) }
      ThemeSection(mode, { mode = it })
    }
  }
}
