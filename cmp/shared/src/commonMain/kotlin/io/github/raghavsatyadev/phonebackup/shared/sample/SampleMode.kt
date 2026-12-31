package io.github.raghavsatyadev.phonebackup.shared.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_info
import io.github.raghavsatyadev.phonebackup.shared.resources.sample_banner_exit
import io.github.raghavsatyadev.phonebackup.shared.resources.sample_banner_title
import io.github.raghavsatyadev.phonebackup.shared.resources.sample_entry_button
import io.github.raghavsatyadev.phonebackup.shared.resources.sample_entry_text
import io.github.raghavsatyadev.phonebackup.shared.resources.sample_entry_title
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Lets someone without the PC server (a store reviewer, a curious user) try the phone app on a
 * made-up PC with sample photos ([SampleServer]). Switching restarts the app, so sample and real
 * data never mix. Only Android offers it ([available]).
 */
interface SampleMode {
  val active: Boolean
  val available: Boolean

  fun start()

  fun exit()
}

/** Desktop: no sample mode. */
object NoSampleMode : SampleMode {
  override val active = false
  override val available = false

  override fun start() {}

  override fun exit() {}
}

/** The way into sample mode, at the bottom of the PC list. */
@Composable
fun SampleModeEntry(mode: SampleMode, modifier: Modifier = Modifier) {
  SampleModeEntryContent(onStart = mode::start, modifier = modifier)
}

/** Stateless sample-mode entry section for the PC list. */
@Composable
fun SampleModeEntryContent(onStart: () -> Unit, modifier: Modifier = Modifier) {
  Column(
    modifier.fillMaxWidth().padding(top = 12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    EnergySectionHeader(
      title = stringResource(Res.string.sample_entry_title),
      hue = EnergyHue.Violet,
    )
    GlassPanel(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
      Column(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          stringResource(Res.string.sample_entry_text),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        EnergySecondaryButton(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
          Text(stringResource(Res.string.sample_entry_button))
        }
      }
    }
  }
}

/** Always on top in sample mode, so nobody takes the sample photos for real ones. */
@Composable
fun SampleModeBanner(mode: SampleMode, modifier: Modifier = Modifier) {
  SampleModeBannerContent(onExit = mode::exit, modifier = modifier)
}

/** Stateless Borealis sample-mode banner shown above the app shell. */
@Composable
fun SampleModeBannerContent(onExit: () -> Unit, modifier: Modifier = Modifier) {
  val auroraTime = remember { mutableFloatStateOf(0f) }
  GlassPanel(
    shape = RoundedCornerShape(0.dp),
    hue = EnergyHue.Violet,
    glow = { 0.35f },
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      Modifier.fillMaxWidth()
        .aurora(
          hue = { EnergyHue.Violet },
          shape = AuroraShape.HORIZON,
          time = auroraTime,
          gain = { 0.35f },
        )
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        painterResource(Res.drawable.ic_info),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(18.dp),
      )
      Text(
        stringResource(Res.string.sample_banner_title),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      EnergyGhostButton(onClick = onExit, hue = EnergyHue.Violet) {
        Text(stringResource(Res.string.sample_banner_exit), fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Preview(name = "Sample Banner - Light", showBackground = true, widthDp = 412)
@Composable
private fun SampleBannerLightPreview() {
  PreviewTheme(dark = false) { SampleModeBannerContent(onExit = {}) }
}

@Preview(
  name = "Sample Banner - Dark",
  showBackground = true,
  widthDp = 412,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SampleBannerDarkPreview() {
  PreviewTheme(dark = true) { SampleModeBannerContent(onExit = {}) }
}
