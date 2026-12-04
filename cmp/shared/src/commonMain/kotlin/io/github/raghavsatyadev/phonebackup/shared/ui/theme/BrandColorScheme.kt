package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// OKLCH-tuned warm alabaster light & royal-navy dusk dark schemes (Tern / Heliotrope M3E profile).
private val primaryLight = Color(0xFF2B50AA)
private val onPrimaryLight = Color(0xFFFFFFFF)
private val primaryContainerLight = Color(0xFFD8E2FF)
private val onPrimaryContainerLight = Color(0xFF0A2463)
private val inversePrimaryLight = Color(0xFFAEC6FF)
private val secondaryLight = Color(0xFF4A5878)
private val onSecondaryLight = Color(0xFFFFFFFF)
private val secondaryContainerLight = Color(0xFFDCE2F3)
private val onSecondaryContainerLight = Color(0xFF19243E)
private val tertiaryLight = Color(0xFF8C5800)
private val onTertiaryLight = Color(0xFFFFFFFF)
private val tertiaryContainerLight = Color(0xFFFFE1B3)
private val onTertiaryContainerLight = Color(0xFF3B2200)
private val backgroundLight = Color(0xFFF9F8F5)
private val onBackgroundLight = Color(0xFF181B24)
private val surfaceLight = Color(0xFFF9F8F5)
private val onSurfaceLight = Color(0xFF181B24)
private val surfaceVariantLight = Color(0xFFE2E3EC)
private val onSurfaceVariantLight = Color(0xFF454B5C)
private val surfaceTintLight = Color(0xFF2B50AA)
private val inverseSurfaceLight = Color(0xFF2B303E)
private val inverseOnSurfaceLight = Color(0xFFF2F1EE)
private val errorLight = Color(0xFFB3261E)
private val onErrorLight = Color(0xFFFFFFFF)
private val errorContainerLight = Color(0xFFF9DEDC)
private val onErrorContainerLight = Color(0xFF410E0B)
private val outlineLight = Color(0xFF73798B)
private val outlineVariantLight = Color(0xFFC4C8D4)
private val scrimLight = Color(0xFF000000)
private val surfaceBrightLight = Color(0xFFFDFCFA)
private val surfaceContainerLowestLight = Color(0xFFFFFFFF)
private val surfaceContainerLowLight = Color(0xFFF3F1EC)
private val surfaceContainerLight = Color(0xFFECEAE3)
private val surfaceContainerHighLight = Color(0xFFE5E3DB)
private val surfaceContainerHighestLight = Color(0xFFDDDAD1)
private val surfaceDimLight = Color(0xFFD6D3C9)
private val primaryFixedLight = Color(0xFFD8E2FF)
private val primaryFixedDimLight = Color(0xFFAEC6FF)
private val onPrimaryFixedLight = Color(0xFF051A4D)
private val onPrimaryFixedVariantLight = Color(0xFF1B3F94)
private val secondaryFixedLight = Color(0xFFDCE2F3)
private val secondaryFixedDimLight = Color(0xFFB8C5E2)
private val onSecondaryFixedLight = Color(0xFF121C34)
private val onSecondaryFixedVariantLight = Color(0xFF354361)
private val tertiaryFixedLight = Color(0xFFFFD07B)
private val tertiaryFixedDimLight = Color(0xFFE09A2B)
private val onTertiaryFixedLight = Color(0xFF2D1900)
private val onTertiaryFixedVariantLight = Color(0xFF663F00)

private val primaryDark = Color(0xFFAEC6FF)
private val onPrimaryDark = Color(0xFF0E2B6B)
private val primaryContainerDark = Color(0xFF224292)
private val onPrimaryContainerDark = Color(0xFFD9E4FF)
private val inversePrimaryDark = Color(0xFF2B50AA)
private val secondaryDark = Color(0xFFB8C5E2)
private val onSecondaryDark = Color(0xFF222F4B)
private val secondaryContainerDark = Color(0xFF2E3B59)
private val onSecondaryContainerDark = Color(0xFFDCE4F8)
private val tertiaryDark = Color(0xFFFFD07B)
private val onTertiaryDark = Color(0xFF472A00)
private val tertiaryContainerDark = Color(0xFF5C3900)
private val onTertiaryContainerDark = Color(0xFFFFE2B0)
private val backgroundDark = Color(0xFF121622)
private val onBackgroundDark = Color(0xFFE3E7F4)
private val surfaceDark = Color(0xFF121622)
private val onSurfaceDark = Color(0xFFE3E7F4)
private val surfaceVariantDark = Color(0xFF252D42)
private val onSurfaceVariantDark = Color(0xFFB5BDD1)
private val surfaceTintDark = Color(0xFFAEC6FF)
private val inverseSurfaceDark = Color(0xFFE3E7F4)
private val inverseOnSurfaceDark = Color(0xFF282E3E)
private val errorDark = Color(0xFFFFB4AB)
private val onErrorDark = Color(0xFF690005)
private val errorContainerDark = Color(0xFF8C1D18)
private val onErrorContainerDark = Color(0xFFFFDAD6)
private val outlineDark = Color(0xFF7E879D)
private val outlineVariantDark = Color(0xFF374057)
private val scrimDark = Color(0xFF000000)
private val surfaceBrightDark = Color(0xFF313A54)
private val surfaceContainerLowestDark = Color(0xFF0D1019)
private val surfaceContainerLowDark = Color(0xFF171C2B)
private val surfaceContainerDark = Color(0xFF1C2234)
private val surfaceContainerHighDark = Color(0xFF22293D)
private val surfaceContainerHighestDark = Color(0xFF283046)
private val surfaceDimDark = Color(0xFF0F131D)
private val primaryFixedDark = Color(0xFFD8E2FF)
private val primaryFixedDimDark = Color(0xFFAEC6FF)
private val onPrimaryFixedDark = Color(0xFF051A4D)
private val onPrimaryFixedVariantDark = Color(0xFF1B3F94)
private val secondaryFixedDark = Color(0xFFDCE2F3)
private val secondaryFixedDimDark = Color(0xFFB8C5E2)
private val onSecondaryFixedDark = Color(0xFF121C34)
private val onSecondaryFixedVariantDark = Color(0xFF354361)
private val tertiaryFixedDark = Color(0xFFFFD07B)
private val tertiaryFixedDimDark = Color(0xFFE09A2B)
private val onTertiaryFixedDark = Color(0xFF2D1900)
private val onTertiaryFixedVariantDark = Color(0xFF663F00)

/** Harmonized semantic container/ink/accent triple for multi-hue Bento stat tiles. */
@Immutable
data class BackupSemanticTone(
  val container: Color,
  val onContainer: Color,
  val accent: Color,
) {
  val secondaryInk: Color
    get() = onContainer.copy(alpha = 0.76f)
}

@Immutable
data class BackupSemanticColors(
  val cobalt: BackupSemanticTone,
  val emerald: BackupSemanticTone,
  val amber: BackupSemanticTone,
  val plum: BackupSemanticTone,
)

internal val LightBackupSemantics =
  BackupSemanticColors(
    cobalt = BackupSemanticTone(Color(0xFFDEE6FC), Color(0xFF0E2966), Color(0xFF2B50AA)),
    emerald = BackupSemanticTone(Color(0xFFDCF2E5), Color(0xFF0D3A24), Color(0xFF196B44)),
    amber = BackupSemanticTone(Color(0xFFFAE9C8), Color(0xFF472C00), Color(0xFFE09A2B)),
    plum = BackupSemanticTone(Color(0xFFEAE1F8), Color(0xFF2D1D4E), Color(0xFF6847A6)),
  )

internal val DarkBackupSemantics =
  BackupSemanticColors(
    cobalt = BackupSemanticTone(Color(0xFF1B2B4E), Color(0xFFD8E4FF), Color(0xFFAEC6FF)),
    emerald = BackupSemanticTone(Color(0xFF163628), Color(0xFFD1F6E1), Color(0xFF79DC9F)),
    amber = BackupSemanticTone(Color(0xFF3B2B12), Color(0xFFFFE5B8), Color(0xFFFFD07B)),
    plum = BackupSemanticTone(Color(0xFF2D2345), Color(0xFFE9DDFF), Color(0xFFC4ADFA)),
  )

val LocalBackupSemanticColors = staticCompositionLocalOf { LightBackupSemantics }

internal val BrandLightScheme =
  lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    inversePrimary = inversePrimaryLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    surfaceTint = surfaceTintLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceDim = surfaceDimLight,
    primaryFixed = primaryFixedLight,
    primaryFixedDim = primaryFixedDimLight,
    onPrimaryFixed = onPrimaryFixedLight,
    onPrimaryFixedVariant = onPrimaryFixedVariantLight,
    secondaryFixed = secondaryFixedLight,
    secondaryFixedDim = secondaryFixedDimLight,
    onSecondaryFixed = onSecondaryFixedLight,
    onSecondaryFixedVariant = onSecondaryFixedVariantLight,
    tertiaryFixed = tertiaryFixedLight,
    tertiaryFixedDim = tertiaryFixedDimLight,
    onTertiaryFixed = onTertiaryFixedLight,
    onTertiaryFixedVariant = onTertiaryFixedVariantLight,
  )

internal val BrandDarkScheme =
  darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    inversePrimary = inversePrimaryDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    surfaceTint = surfaceTintDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceDim = surfaceDimDark,
    primaryFixed = primaryFixedDark,
    primaryFixedDim = primaryFixedDimDark,
    onPrimaryFixed = onPrimaryFixedDark,
    onPrimaryFixedVariant = onPrimaryFixedVariantDark,
    secondaryFixed = secondaryFixedDark,
    secondaryFixedDim = secondaryFixedDimDark,
    onSecondaryFixed = onSecondaryFixedDark,
    onSecondaryFixedVariant = onSecondaryFixedVariantDark,
    tertiaryFixed = tertiaryFixedDark,
    tertiaryFixedDim = tertiaryFixedDimDark,
    onTertiaryFixed = onTertiaryFixedDark,
    onTertiaryFixedVariant = onTertiaryFixedVariantDark,
  )
