package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.phonebackup.shared.data.FoundServer
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_cancel
import io.github.raghavsatyadev.phonebackup.shared.resources.action_pair
import io.github.raghavsatyadev.phonebackup.shared.resources.action_try_again
import io.github.raghavsatyadev.phonebackup.shared.resources.address_label
import io.github.raghavsatyadev.phonebackup.shared.resources.address_placeholder
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_computer
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_error
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_allow_lan
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_allow_lan_btn
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_asking
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_check_code
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_denied
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_expired
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_found
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_manual_hide
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_manual_toggle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_paired
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_refused
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_searching
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_slow_hint
import io.github.raghavsatyadev.phonebackup.shared.resources.servers_paired
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal const val KEY_MANUAL_ADDRESS = "manual_pc_address"
internal const val FLAG_SHOW_MANUAL = "show_manual_pc_address"

/**
 * In-place Borealis phone pairing UI: discovery list, local network prompt, 6-digit code, manual
 * IP.
 */
@Composable
internal fun PhonePairStepBody(
  state: PhoneBackupOnboardingState,
  answers: OnboardingAnswers,
  onUpdateAnswers: ((OnboardingAnswers) -> OnboardingAnswers) -> Unit,
  onStartPair: (address: String, name: String) -> Unit,
  onCancelPair: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val manualAddress = answers.text(KEY_MANUAL_ADDRESS).orEmpty()
  val showManual = answers.flag(FLAG_SHOW_MANUAL)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (state.isPaired) {
      GlassPanel(
        shape = RoundedCornerShape(20.dp),
        hue = EnergyHue.Emerald,
        glow = { 0.55f },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            painterResource(Res.drawable.ic_check_circle),
            null,
            tint = colors.secondary,
            modifier = Modifier.size(22.dp),
          )
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text =
                stringResource(Res.string.onb_phone_pair_paired, state.pairedServerName.orEmpty()),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = state.pairedServerAddress.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurfaceVariant,
            )
          }
        }
      }
    }

    if (state.permissions.localNetworkNeeded && !state.permissions.localNetworkGranted) {
      GlassPanel(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(Res.string.onb_phone_pair_allow_lan),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
          )
          EnergySecondaryButton(onClick = state.permissions.onRequestLocalNetwork) {
            Text(stringResource(Res.string.onb_phone_pair_allow_lan_btn))
          }
        }
      }
    }

    when (val session = state.pairSession) {
      PhonePairSession.Idle -> Unit
      is PhonePairSession.Asking -> {
        GlassPanel(
          shape = RoundedCornerShape(20.dp),
          hue = EnergyHue.Aqua,
          glow = { 0.35f },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            EnergyOpenRing(hue = EnergyHue.Aqua, size = 22.dp)
            Text(
              text = stringResource(Res.string.onb_phone_pair_asking, session.name),
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            EnergyGhostButton(onClick = onCancelPair) {
              Text(stringResource(Res.string.action_cancel))
            }
          }
        }
      }
      is PhonePairSession.Waiting -> {
        val formatted =
          if (session.code.length == 6) "${session.code.take(3)} ${session.code.drop(3)}"
          else session.code
        GlassPanel(
          shape = RoundedCornerShape(20.dp),
          hue = EnergyHue.Aqua,
          glow = { 0.65f },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = stringResource(Res.string.onb_phone_pair_check_code, session.name),
              style = MaterialTheme.typography.bodyMedium,
              textAlign = TextAlign.Center,
            )
            GlassPanel(
              shape = MaterialTheme.shapes.large,
              hue = EnergyHue.Aqua,
              glow = { 0.50f },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = formatted,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                letterSpacing = 5.sp,
                textAlign = TextAlign.Center,
                modifier =
                  Modifier.fillMaxWidth().padding(vertical = 16.dp).semantics {
                    contentDescription = session.code.toList().joinToString(" ")
                  },
              )
            }
            EnergyGhostButton(onClick = onCancelPair) {
              Text(stringResource(Res.string.action_cancel))
            }
          }
        }
      }
      is PhonePairSession.Denied ->
        PairErrorCard(
          text = stringResource(Res.string.onb_phone_pair_denied, session.name),
          onRetry = { onStartPair(session.address, session.name) },
        )
      is PhonePairSession.Expired ->
        PairErrorCard(
          text = stringResource(Res.string.onb_phone_pair_expired),
          onRetry = { onStartPair(session.address, session.name) },
        )
      is PhonePairSession.Failed ->
        PairErrorCard(
          text =
            stringResource(
              if (session.refused) Res.string.onb_phone_pair_refused
              else Res.string.onb_phone_pair_failed,
              session.name,
            ),
          onRetry = { onStartPair(session.address, session.name) },
        )
    }

    if (
      state.pairSession !is PhonePairSession.Waiting &&
        state.pairSession !is PhonePairSession.Asking
    ) {
      if (state.foundServers.isNotEmpty()) {
        EnergySectionHeader(
          title = stringResource(Res.string.onb_phone_pair_found),
          hue = EnergyHue.Aqua,
        )
        state.foundServers.forEach { pc ->
          DiscoveredPcCard(
            pc = pc,
            alreadyPaired =
              state.pairedServerId.isNotBlank() && state.pairedServerId == pc.serverId ||
                state.pairedServerAddress == pc.address,
            onPair = { onStartPair(pc.address, pc.name.ifBlank { pc.address }) },
          )
        }
      } else if (state.permissions.localNetworkGranted) {
        var showSlowHint by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
          delay(5_000L)
          showSlowHint = true
        }
        GlassPanel(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              EnergyOpenRing(hue = EnergyHue.Aqua, size = 20.dp)
              Text(
                text = stringResource(Res.string.onb_phone_pair_searching),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
              )
            }
            if (showSlowHint) {
              Text(
                text = stringResource(Res.string.onb_phone_pair_slow_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
              )
            }
          }
        }
      }

      EnergyGhostButton(
        onClick = { onUpdateAnswers { it.withFlag(FLAG_SHOW_MANUAL, !showManual) } },
        hue = EnergyHue.Aqua,
      ) {
        Text(
          stringResource(
            if (showManual) Res.string.onb_phone_pair_manual_hide
            else Res.string.onb_phone_pair_manual_toggle
          )
        )
      }

      if (showManual) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          EnergyTextField(
            value = manualAddress,
            onValueChange = { value -> onUpdateAnswers { it.withText(KEY_MANUAL_ADDRESS, value) } },
            label = stringResource(Res.string.address_label),
            placeholder = stringResource(Res.string.address_placeholder),
            leadingIcon = {
              Icon(painterResource(Res.drawable.ic_wifi), null, Modifier.size(18.dp))
            },
            singleLine = true,
            keyboardOptions =
              KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions =
              KeyboardActions(
                onDone = {
                  val trimmed = manualAddress.trim()
                  if (trimmed.isNotEmpty()) onStartPair(trimmed, trimmed)
                }
              ),
            modifier = Modifier.fillMaxWidth(),
          )
          EnergySecondaryButton(
            onClick = {
              val trimmed = manualAddress.trim()
              if (trimmed.isNotEmpty()) onStartPair(trimmed, trimmed)
            },
            enabled = manualAddress.trim().isNotEmpty(),
          ) {
            Text(stringResource(Res.string.action_pair))
          }
        }
      }
    }
  }
}

@Composable
private fun DiscoveredPcCard(pc: FoundServer, alreadyPaired: Boolean, onPair: () -> Unit) {
  val colors = MaterialTheme.colorScheme
  GlassPanel(
    shape = RoundedCornerShape(18.dp),
    hue = if (alreadyPaired) EnergyHue.Emerald else null,
    glow = { if (alreadyPaired) 0.45f else 0f },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(painterResource(Res.drawable.ic_computer), null, tint = colors.primary)
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = pc.name.ifBlank { pc.address },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = pc.address,
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
        )
      }
      if (alreadyPaired) {
        EnergyBadge(hue = EnergyHue.Emerald) { Text(stringResource(Res.string.servers_paired)) }
      } else {
        EnergySecondaryButton(onClick = onPair) { Text(stringResource(Res.string.action_pair)) }
      }
    }
  }
}

@Composable
private fun PairErrorCard(text: String, onRetry: () -> Unit) {
  GlassPanel(
    shape = RoundedCornerShape(18.dp),
    hue = EnergyHue.Coral,
    glow = { 0.55f },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          painterResource(Res.drawable.ic_error),
          null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
      }
      EnergySecondaryButton(onClick = onRetry) { Text(stringResource(Res.string.action_try_again)) }
    }
  }
}

@Preview(name = "Phone Pair Waiting - Light", showBackground = true, widthDp = 412)
@Composable
private fun PhonePairWaitingLightPreview() {
  PreviewTheme(dark = false) {
    PhonePairStepBody(
      state =
        PhoneBackupOnboardingState(
          foundServers =
            listOf(FoundServer("srv-1", "Living Room PC", listOf("192.168.1.20"), 9877)),
          pairSession = PhonePairSession.Waiting("Living Room PC", "192.168.1.20", "428913"),
        ),
      answers = OnboardingAnswers(),
      onUpdateAnswers = {},
      onStartPair = { _, _ -> },
      onCancelPair = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "Phone Pair Paired - Dark",
  showBackground = true,
  widthDp = 412,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PhonePairPairedDarkPreview() {
  PreviewTheme(dark = true) {
    PhonePairStepBody(
      state =
        PhoneBackupOnboardingState(
          pairedServerId = "srv-1",
          pairedServerName = "Living Room PC",
          pairedServerAddress = "192.168.1.20",
          foundServers =
            listOf(FoundServer("srv-1", "Living Room PC", listOf("192.168.1.20"), 9877)),
        ),
      answers = OnboardingAnswers().withFlag(FLAG_SHOW_MANUAL, true),
      onUpdateAnswers = {},
      onStartPair = { _, _ -> },
      onCancelPair = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}
