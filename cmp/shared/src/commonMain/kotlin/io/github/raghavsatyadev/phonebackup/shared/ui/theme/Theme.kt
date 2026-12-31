@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme

private val appShapes =
  Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

/**
 * Borealis AI-Era theme for PhoneBackup: pure OLED black / crisp white canvas, Aqua transfer beam
 * primary, Emerald synced secondary, and Gold people/telemetry tertiary.
 */
@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
  val colors =
    if (dark) {
      energyDarkColorScheme(
        hue = EnergyHue.Aqua,
        secondary = EnergyHue.Emerald,
        tertiary = EnergyHue.Gold,
      )
    } else {
      energyLightColorScheme(
        hue = EnergyHue.Aqua,
        secondary = EnergyHue.Emerald,
        tertiary = EnergyHue.Gold,
      )
    }
  val semantics = if (dark) DarkBackupSemantics else LightBackupSemantics
  CompositionLocalProvider(
    LocalAppEnergyHue provides EnergyHue.Aqua,
    LocalBackupSemanticColors provides semantics,
  ) {
    MaterialExpressiveTheme(
      colorScheme = colors,
      typography = appTypography(dark),
      motionScheme = MotionScheme.expressive(),
      shapes = appShapes,
    ) {
      CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
    }
  }
}
