package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ThemeRevealHost
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeToggleButton

/** The saved light/dark mode and how to change it. */
@Immutable
class ThemeToggle(val mode: AppThemeMode, val set: (AppThemeMode) -> Unit)

/** Set by the app root; null elsewhere (previews), where [ThemeToggleButton] shows nothing. */
val LocalThemeToggle = staticCompositionLocalOf<ThemeToggle?> { null }

/**
 * The top-bar light/dark toggle. The new colours grow in as a circle from this button (AppKit
 * [ExpressiveThemeToggleButton] inside the app's [ThemeRevealHost]).
 */
@Composable
fun ThemeToggleButton(modifier: Modifier = Modifier) {
  val toggle = LocalThemeToggle.current ?: return
  ExpressiveThemeToggleButton(toggle.mode, toggle.set, modifier)
}

@Preview
@Composable
private fun ThemeToggleButtonLightPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.LIGHT) }
  ThemeRevealHost(themeKey = mode) {
    AppTheme(dark = mode.isDark) { Surface { ExpressiveThemeToggleButton(mode, { mode = it }) } }
  }
}

@Preview
@Composable
private fun ThemeToggleButtonDarkPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.DARK) }
  ThemeRevealHost(themeKey = mode) {
    AppTheme(dark = mode.isDark) { Surface { ExpressiveThemeToggleButton(mode, { mode = it }) } }
  }
}
