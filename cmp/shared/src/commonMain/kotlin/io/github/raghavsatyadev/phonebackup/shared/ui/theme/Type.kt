package io.github.raghavsatyadev.phonebackup.shared.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.gflex_variable
import org.jetbrains.compose.resources.Font as ResourceFont

private const val TABULAR_FIGURES = "tnum"

/** Monospace family reserved strictly for file paths, serials, and pairing codes. */
val AppMonoFontFamily: FontFamily = FontFamily.Monospace

@Composable
private fun gflexFont(
  weight: FontWeight,
  opsz: Float,
  rond: Float,
  wdth: Float = 100f,
  grad: Float = 0f,
): Font =
  ResourceFont(
    resource = Res.font.gflex_variable,
    weight = weight,
    style = FontStyle.Normal,
    variationSettings =
      FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.width(wdth),
        FontVariation.Setting("opsz", opsz),
        FontVariation.Setting("ROND", rond),
        FontVariation.Setting("GRAD", grad),
      ),
  )

/**
 * `Google Sans Flex` variable typography across Android and Desktop with optical sizing, rounded
 * M3E display terminals, dark-mode grade compensation (`GRAD = -25`), and tabular numerals (`tnum`)
 * on all display, headline, title, and label styles so live byte counts, speeds, and percentages never jitter.
 */
@Composable
fun appTypography(darkTheme: Boolean): Typography {
  val bodyGrade = if (darkTheme) -25f else 0f
  val displayGrade = if (darkTheme) -12f else 0f

  val displayFamily =
    FontFamily(
      gflexFont(FontWeight.SemiBold, opsz = 84f, rond = 50f, wdth = 105f, grad = displayGrade),
      gflexFont(FontWeight.Bold, opsz = 84f, rond = 50f, wdth = 105f, grad = displayGrade),
    )
  val headlineFamily =
    FontFamily(
      gflexFont(FontWeight.Medium, opsz = 48f, rond = 50f, wdth = 104f, grad = displayGrade),
      gflexFont(FontWeight.SemiBold, opsz = 48f, rond = 50f, wdth = 104f, grad = displayGrade),
      gflexFont(FontWeight.Bold, opsz = 48f, rond = 50f, wdth = 104f, grad = displayGrade),
    )
  val titleBodyFamily =
    FontFamily(
      gflexFont(FontWeight.Normal, opsz = 18f, rond = 15f, wdth = 100f, grad = bodyGrade),
      gflexFont(FontWeight.Medium, opsz = 18f, rond = 15f, wdth = 100f, grad = bodyGrade),
      gflexFont(FontWeight.SemiBold, opsz = 18f, rond = 15f, wdth = 100f, grad = bodyGrade),
      gflexFont(FontWeight.Bold, opsz = 18f, rond = 15f, wdth = 100f, grad = bodyGrade),
    )
  val compactFamily =
    FontFamily(
      gflexFont(FontWeight.Normal, opsz = 14f, rond = 15f, wdth = 100f, grad = bodyGrade),
      gflexFont(FontWeight.Medium, opsz = 14f, rond = 15f, wdth = 100f, grad = bodyGrade),
      gflexFont(FontWeight.SemiBold, opsz = 14f, rond = 15f, wdth = 100f, grad = bodyGrade),
    )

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
