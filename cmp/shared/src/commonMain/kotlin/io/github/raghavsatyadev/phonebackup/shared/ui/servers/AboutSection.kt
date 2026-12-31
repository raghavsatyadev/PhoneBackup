package io.github.raghavsatyadev.phonebackup.shared.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.EcosystemApps
import io.github.raghavsatyadev.appkit.components.RelatedAppsSection
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyRow
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.about_title
import io.github.raghavsatyadev.phonebackup.shared.resources.check_updates
import io.github.raghavsatyadev.phonebackup.shared.resources.privacy_policy
import io.github.raghavsatyadev.phonebackup.shared.resources.privacy_policy_hint
import org.jetbrains.compose.resources.stringResource

/** The public privacy policy (also linked from the store listing). */
const val PRIVACY_POLICY_URL = "https://raghavsatyadev.github.io/projects/phonebackup/privacy/"

/**
 * "About" at the bottom of the PC list: privacy policy, optional self-update check, and ecosystem
 * apps.
 */
@Composable
fun AboutSection(modifier: Modifier = Modifier, onCheckForUpdates: (() -> Unit)? = null) {
  val uri = LocalUriHandler.current
  Column(
    modifier = modifier.fillMaxWidth().padding(top = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    EnergySectionHeader(title = stringResource(Res.string.about_title), hue = EnergyHue.Aqua)
    GlassPanel(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
      Column(Modifier.fillMaxWidth()) {
        EnergyRow(
          title = stringResource(Res.string.privacy_policy),
          subtitle = stringResource(Res.string.privacy_policy_hint),
          onClick = { uri.openUri(PRIVACY_POLICY_URL) },
        )
        if (onCheckForUpdates != null) {
          EnergyDivider(Modifier.padding(horizontal = 16.dp))
          EnergyRow(
            title = stringResource(Res.string.check_updates),
            onClick = onCheckForUpdates,
          )
        }
      }
    }
    RelatedAppsSection(
      apps =
        listOfNotNull(
          EcosystemApps.DeskDeck,
          EcosystemApps.DashLink,
          EcosystemApps.ReleaseDeck.takeIf { onCheckForUpdates != null },
        )
    )
  }
}
