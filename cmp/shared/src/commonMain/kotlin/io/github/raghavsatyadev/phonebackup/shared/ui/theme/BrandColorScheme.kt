package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Teal palette taken from the PhoneBackup logo, with amber for attention.
private val primaryLight = Color(0xFF006561)
private val onPrimaryLight = Color(0xFFFFFFFF)
private val primaryContainerLight = Color(0xFF9CF1EC)
private val onPrimaryContainerLight = Color(0xFF002927)
private val inversePrimaryLight = Color(0xFF6BD8D2)
private val secondaryLight = Color(0xFF466463)
private val onSecondaryLight = Color(0xFFFFFFFF)
private val secondaryContainerLight = Color(0xFFC8E9E7)
private val onSecondaryContainerLight = Color(0xFF082828)
private val tertiaryLight = Color(0xFF845400)
private val onTertiaryLight = Color(0xFFFFFFFF)
private val tertiaryContainerLight = Color(0xFFFFDDB6)
private val onTertiaryContainerLight = Color(0xFF351F00)
private val backgroundLight = Color(0xFFF7FAF9)
private val onBackgroundLight = Color(0xFF181F1E)
private val surfaceLight = Color(0xFFF7FAF9)
private val onSurfaceLight = Color(0xFF181F1E)
private val surfaceVariantLight = Color(0xFFDDE7E6)
private val onSurfaceVariantLight = Color(0xFF3F4948)
private val surfaceTintLight = Color(0xFF006561)
private val inverseSurfaceLight = Color(0xFF2B3231)
private val inverseOnSurfaceLight = Color(0xFFEFF1F0)
private val errorLight = Color(0xFFBA1A1A)
private val onErrorLight = Color(0xFFFFFFFF)
private val errorContainerLight = Color(0xFFFFDAD6)
private val onErrorContainerLight = Color(0xFF500003)
private val outlineLight = Color(0xFF6F7978)
private val outlineVariantLight = Color(0xFFBEC9C7)
private val scrimLight = Color(0xFF000000)
private val surfaceBrightLight = Color(0xFFF7FAF9)
private val surfaceContainerLowestLight = Color(0xFFFFFFFF)
private val surfaceContainerLowLight = Color(0xFFF2F4F3)
private val surfaceContainerLight = Color(0xFFEBEFEE)
private val surfaceContainerHighLight = Color(0xFFE4E9E8)
private val surfaceContainerHighestLight = Color(0xFFDEE4E3)
private val surfaceDimLight = Color(0xFFD5DBDA)
private val primaryFixedLight = Color(0xFF9CF1EC)
private val primaryFixedDimLight = Color(0xFF6BD8D2)
private val onPrimaryFixedLight = Color(0xFF00201F)
private val onPrimaryFixedVariantLight = Color(0xFF00504D)
private val secondaryFixedLight = Color(0xFFC8E9E7)
private val secondaryFixedDimLight = Color(0xFFADCDCB)
private val onSecondaryFixedLight = Color(0xFF00201F)
private val onSecondaryFixedVariantLight = Color(0xFF2E4C4B)
private val tertiaryFixedLight = Color(0xFFFFDDB6)
private val tertiaryFixedDimLight = Color(0xFFFFB95A)
private val onTertiaryFixedLight = Color(0xFF2A1800)
private val onTertiaryFixedVariantLight = Color(0xFF643F00)

private val primaryDark = Color(0xFF6BD8D2)
private val onPrimaryDark = Color(0xFF002E2C)
private val primaryContainerDark = Color(0xFF004B48)
private val onPrimaryContainerDark = Color(0xFF9FF4EF)
private val inversePrimaryDark = Color(0xFF006561)
private val secondaryDark = Color(0xFFADCDCB)
private val onSecondaryDark = Color(0xFF0D2C2C)
private val secondaryContainerDark = Color(0xFF294746)
private val onSecondaryContainerDark = Color(0xFFCBECEA)
private val tertiaryDark = Color(0xFFFFB95A)
private val onTertiaryDark = Color(0xFF3A2300)
private val tertiaryContainerDark = Color(0xFF5E3B00)
private val onTertiaryContainerDark = Color(0xFFFFE0BE)
private val backgroundDark = Color(0xFF0D1616)
private val onBackgroundDark = Color(0xFFE2E6E5)
private val surfaceDark = Color(0xFF0D1616)
private val onSurfaceDark = Color(0xFFE2E6E5)
private val surfaceVariantDark = Color(0xFF2E3C3B)
private val onSurfaceVariantDark = Color(0xFFB9C3C2)
private val surfaceTintDark = Color(0xFF6BD8D2)
private val inverseSurfaceDark = Color(0xFFE2E6E5)
private val inverseOnSurfaceDark = Color(0xFF263030)
private val errorDark = Color(0xFFFFB4AB)
private val onErrorDark = Color(0xFF580003)
private val errorContainerDark = Color(0xFF801B17)
private val onErrorContainerDark = Color(0xFFFFDEDA)
private val outlineDark = Color(0xFF838E8D)
private val outlineVariantDark = Color(0xFF394746)
private val scrimDark = Color(0xFF000000)
private val surfaceBrightDark = Color(0xFF2F3B3B)
private val surfaceContainerLowestDark = Color(0xFF090F0F)
private val surfaceContainerLowDark = Color(0xFF131C1C)
private val surfaceContainerDark = Color(0xFF172221)
private val surfaceContainerHighDark = Color(0xFF1E2A2A)
private val surfaceContainerHighestDark = Color(0xFF263332)
private val surfaceDimDark = Color(0xFF0A1413)
private val primaryFixedDark = Color(0xFF9CF1EC)
private val primaryFixedDimDark = Color(0xFF6BD8D2)
private val onPrimaryFixedDark = Color(0xFF00201F)
private val onPrimaryFixedVariantDark = Color(0xFF00504D)
private val secondaryFixedDark = Color(0xFFC8E9E7)
private val secondaryFixedDimDark = Color(0xFFADCDCB)
private val onSecondaryFixedDark = Color(0xFF00201F)
private val onSecondaryFixedVariantDark = Color(0xFF2E4C4B)
private val tertiaryFixedDark = Color(0xFFFFDDB6)
private val tertiaryFixedDimDark = Color(0xFFFFB95A)
private val onTertiaryFixedDark = Color(0xFF2A1800)
private val onTertiaryFixedVariantDark = Color(0xFF643F00)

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
  val teal: BackupSemanticTone,
  val emerald: BackupSemanticTone,
  val amber: BackupSemanticTone,
  val plum: BackupSemanticTone,
)

internal val LightBackupSemantics =
  BackupSemanticColors(
    teal = BackupSemanticTone(Color(0xFFD0EEEB), Color(0xFF003231), Color(0xFF006A67)),
    emerald = BackupSemanticTone(Color(0xFFDCF2E5), Color(0xFF0D3A24), Color(0xFF196B44)),
    amber = BackupSemanticTone(Color(0xFFFAE9C8), Color(0xFF472C00), Color(0xFFE09A2B)),
    plum = BackupSemanticTone(Color(0xFFEAE1F8), Color(0xFF2D1D4E), Color(0xFF6847A6)),
  )

internal val DarkBackupSemantics =
  BackupSemanticColors(
    teal = BackupSemanticTone(Color(0xFF0D3634), Color(0xFFC8F0ED), Color(0xFF6BD8D2)),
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
