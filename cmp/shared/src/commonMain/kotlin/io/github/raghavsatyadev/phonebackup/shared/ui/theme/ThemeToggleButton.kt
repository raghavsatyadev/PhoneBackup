@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_dark_mode
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_light_mode
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_dark
import io.github.raghavsatyadev.phonebackup.shared.resources.theme_light
import io.github.raghavsatyadev.phonebackup.shared.ui.IconTooltip
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Whether the app shows dark colours now, and how to switch to light or dark (`true` is dark). */
@Immutable
class ThemeToggle(val dark: Boolean, val set: (Boolean) -> Unit)

/** Set by the app root; null elsewhere (previews), where [ThemeToggleButton] shows nothing. */
val LocalThemeToggle = staticCompositionLocalOf<ThemeToggle?> { null }

/**
 * A sun (while dark) or moon (while light) button for a top bar that flips between light and dark.
 * The new colours are uncovered by a circle that grows from this button. Settings keeps the
 * "follow the system" option.
 */
@Composable
fun ThemeToggleButton(modifier: Modifier = Modifier) {
  val toggle = LocalThemeToggle.current ?: return
  ThemeToggleButtonContent(toggle.dark, toggle.set, modifier)
}

/** Stateless [ThemeToggleButton]: [onToggle] receives the dark value to switch to. */
@Composable
fun ThemeToggleButtonContent(
  dark: Boolean,
  onToggle: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val reveal = rememberThemeRevealTrigger()
  // The label says what a tap does: "Light" while dark, "Dark" while light.
  val label = stringResource(if (dark) Res.string.theme_light else Res.string.theme_dark)
  IconTooltip(label, modifier = modifier) {
    IconButton(
      onClick = { reveal.run(!dark) { onToggle(!dark) } },
      shapes = IconButtonDefaults.shapes(),
      modifier = reveal.modifier,
    ) {
      val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
      AnimatedContent(
        targetState = dark,
        transitionSpec = {
          (fadeIn(effects) + scaleIn(effects, 0.6f)) togetherWith fadeOut(effects)
        },
        label = "theme icon",
      ) { shownDark ->
        Icon(
          painterResource(if (shownDark) Res.drawable.ic_light_mode else Res.drawable.ic_dark_mode),
          contentDescription = label,
        )
      }
    }
  }
}

@Preview
@Composable
private fun ThemeToggleButtonLightPreview() {
  AppTheme(dark = false) {
    Surface {
      var dark by remember { mutableStateOf(false) }
      ThemeToggleButtonContent(dark, { dark = it })
    }
  }
}

@Preview
@Composable
private fun ThemeToggleButtonDarkPreview() {
  AppTheme(dark = true) {
    Surface {
      var dark by remember { mutableStateOf(true) }
      ThemeToggleButtonContent(dark, { dark = it })
    }
  }
}
