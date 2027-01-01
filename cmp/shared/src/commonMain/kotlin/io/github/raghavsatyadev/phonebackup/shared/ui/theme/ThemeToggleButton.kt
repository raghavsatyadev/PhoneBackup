package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyThemeToggleButton
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ThemeRevealHost
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_to_dark
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_to_light
import org.jetbrains.compose.resources.stringResource

/** The saved light/dark mode and how to change it. */
@Immutable class ThemeToggle(val mode: AppThemeMode, val set: (AppThemeMode) -> Unit)

/** Set by the app root; null elsewhere (previews), where [ThemeToggleButton] shows nothing. */
val LocalThemeToggle = staticCompositionLocalOf<ThemeToggle?> { null }

/**
 * The top-bar light/dark toggle. The new colours grow in as a circle from this button (AppKit
 * [EnergyThemeToggleButton] inside the app's [ThemeRevealHost]).
 */
@Composable
fun ThemeToggleButton(modifier: Modifier = Modifier) {
  val toggle = LocalThemeToggle.current ?: return
  EnergyThemeToggleButton(
    mode = toggle.mode,
    onModeChange = toggle.set,
    toLightLabel = stringResource(Res.string.theme_to_light),
    toDarkLabel = stringResource(Res.string.theme_to_dark),
    modifier = modifier,
  )
}

@Preview
@Composable
private fun ThemeToggleButtonLightPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.LIGHT) }
  ThemeRevealHost(themeKey = mode) {
    AppTheme(dark = mode.isDark) {
      Box(Modifier.background(MaterialTheme.colorScheme.background).padding(12.dp)) {
        EnergyThemeToggleButton(mode, { mode = it }, "Light", "Dark")
      }
    }
  }
}

@Preview
@Composable
private fun ThemeToggleButtonDarkPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.DARK) }
  ThemeRevealHost(themeKey = mode) {
    AppTheme(dark = mode.isDark) {
      Box(Modifier.background(MaterialTheme.colorScheme.background).padding(12.dp)) {
        EnergyThemeToggleButton(mode, { mode = it }, "Light", "Dark")
      }
    }
  }
}
