package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import io.github.raghavsatyadev.appkit.theme.ui.flexFontFamily

private const val TABULAR_FIGURES = "tnum"

/** Monospace family reserved strictly for file paths, serials, and pairing codes. */
val AppMonoFontFamily: FontFamily = FontFamily.Monospace

/**
 * `Google Sans Flex` variable typography across Android and Desktop with optical sizing, rounded
 * M3E display terminals, dark-mode grade compensation (`GRAD = -25`), and tabular numerals (`tnum`)
 * on all display, headline, title, and label styles so live byte counts, speeds, and percentages never jitter.
 */
@Composable
fun appTypography(darkTheme: Boolean): Typography {
  val bodyGrade = if (darkTheme) -25f else 0f
  val displayGrade = if (darkTheme) -12f else 0f

  val displayFamily = flexFontFamily(opsz = 84f, wdth = 105f, rond = 50f, grad = displayGrade)
  val headlineFamily = flexFontFamily(opsz = 48f, wdth = 104f, rond = 50f, grad = displayGrade)
  val titleBodyFamily = flexFontFamily(opsz = 18f, wdth = 100f, rond = 15f, grad = bodyGrade)
  val compactFamily = flexFontFamily(opsz = 14f, wdth = 100f, rond = 15f, grad = bodyGrade)

  val baseline = Typography()
  return Typography(
    displayLarge =
      baseline.displayLarge.copy(
        fontFamily = displayFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.025).em,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    displayMedium =
      baseline.displayMedium.copy(
        fontFamily = displayFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.022).em,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    displaySmall =
      baseline.displaySmall.copy(
        fontFamily = displayFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    headlineLarge =
      baseline.headlineLarge.copy(
        fontFamily = headlineFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    headlineMedium =
      baseline.headlineMedium.copy(
        fontFamily = headlineFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.018).em,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    headlineSmall =
      baseline.headlineSmall.copy(
        fontFamily = headlineFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.015).em,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    titleLarge =
      baseline.titleLarge.copy(
        fontFamily = titleBodyFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.01).em,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    titleMedium =
      baseline.titleMedium.copy(
        fontFamily = titleBodyFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    titleSmall =
      baseline.titleSmall.copy(
        fontFamily = compactFamily,
        fontWeight = FontWeight.Medium,
      ),
    bodyLarge =
      baseline.bodyLarge.copy(
        fontFamily = titleBodyFamily,
        fontWeight = FontWeight.Normal,
      ),
    bodyMedium =
      baseline.bodyMedium.copy(
        fontFamily = compactFamily,
        fontWeight = FontWeight.Normal,
      ),
    bodySmall =
      baseline.bodySmall.copy(
        fontFamily = compactFamily,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    labelLarge =
      baseline.labelLarge.copy(
        fontFamily = compactFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    labelMedium =
      baseline.labelMedium.copy(
        fontFamily = compactFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
    labelSmall =
      baseline.labelSmall.copy(
        fontFamily = compactFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TABULAR_FIGURES,
      ),
  )
}
