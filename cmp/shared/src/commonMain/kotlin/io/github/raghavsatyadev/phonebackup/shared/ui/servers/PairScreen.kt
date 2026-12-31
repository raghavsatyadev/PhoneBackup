@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.servers

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIcon
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_back
import io.github.raghavsatyadev.phonebackup.shared.resources.action_done
import io.github.raghavsatyadev.phonebackup.shared.resources.action_try_again
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_arrow_back
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_error
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_allowed
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_asking
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_check_code
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_dashboard_hint
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_denied
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_expired
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_title
import io.github.raghavsatyadev.phonebackup.shared.resources.pair_waiting
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.DelayedLoadingIndicator
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PairRoute(viewModel: PairViewModel, name: String, onBack: () -> Unit, onDone: () -> Unit) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  PairContent(state, name, onBack, onRetry = viewModel::start, onDone = onDone)
}

/** Stateless Borealis pairing screen: shows the 6-digit code, loading state, or final outcome. */
@Composable
fun PairContent(
  state: PairState,
  name: String,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val stageHue =
    when (state) {
      is PairState.Allowed -> EnergyHue.Emerald
      PairState.Denied,
      PairState.Expired,
      is PairState.Failed -> EnergyHue.Coral
      else -> EnergyHue.Aqua
    }
  EnergyScaffold(
    modifier = modifier,
    topBar = {
      Row(
        modifier =
          Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconTooltip(stringResource(Res.string.action_back)) {
          EnergyIconButton(onClick = onBack, hue = stageHue) {
            Icon(
              painterResource(Res.drawable.ic_arrow_back),
              stringResource(Res.string.action_back),
            )
          }
        }
        Text(
          stringResource(Res.string.pair_title, name),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
    },
  ) { padding ->
    Box(Modifier.fillMaxSize()) {
      StageLight(hue = { stageHue }, gain = { 0.32f })
      AnimatedContent(
        targetState = state,
        contentKey = { it::class },
        modifier = Modifier.fillMaxSize().padding(padding),
        label = "pair",
      ) { s ->
        Column(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          when (s) {
            PairState.Asking -> {
              DelayedLoadingIndicator(size = 52.dp)
              Body(stringResource(Res.string.pair_asking))
            }
            is PairState.Waiting -> Waiting(s.code)
            is PairState.Allowed -> {
              Outcome(ok = true, text = stringResource(Res.string.pair_allowed, s.name))
              Action(stringResource(Res.string.action_done), EnergyHue.Emerald, onDone)
            }
            PairState.Denied -> Failed(stringResource(Res.string.pair_denied), onRetry)
            PairState.Expired -> Failed(stringResource(Res.string.pair_expired), onRetry)
            is PairState.Failed -> Failed(stringResource(Res.string.pair_failed, s.reason), onRetry)
          }
        }
      }
    }
  }
}

@Preview(name = "Waiting - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun PairWaitingLightPreview() {
  PreviewTheme(dark = false) {
    PairContent(
      state = PairState.Waiting("428913"),
      name = "Raghav-PC",
      onBack = {},
      onRetry = {},
      onDone = {},
    )
  }
}

@Preview(
  name = "Waiting - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PairWaitingDarkPreview() {
  PreviewTheme(dark = true) {
    PairContent(
      state = PairState.Waiting("428913"),
      name = "Raghav-PC",
      onBack = {},
      onRetry = {},
      onDone = {},
    )
  }
}

@Preview(name = "Asking", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairAskingPreview() {
  PreviewTheme(dark = false) {
    PairContent(
      state = PairState.Asking,
      name = "Raghav-PC",
      onBack = {},
      onRetry = {},
      onDone = {},
    )
  }
}

@Preview(name = "Allowed", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairAllowedPreview() {
  PreviewTheme(dark = false) {
    PairContent(
      state = PairState.Allowed("Raghav-PC"),
      name = "Raghav-PC",
      onBack = {},
      onRetry = {},
      onDone = {},
    )
  }
}

@Preview(name = "Denied", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairDeniedPreview() {
  PreviewTheme(dark = false) {
    PairContent(
      state = PairState.Denied,
      name = "Raghav-PC",
      onBack = {},
      onRetry = {},
      onDone = {},
    )
  }
}

@Preview(name = "Expired", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairExpiredPreview() {
  PreviewTheme(dark = false) {
    PairContent(
      state = PairState.Expired,
      name = "Raghav-PC",
      onBack = {},
      onRetry = {},
      onDone = {},
    )
  }
}

@Preview(name = "Failed", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairFailedPreview() {
  PreviewTheme(dark = false) {
    PairContent(
      state = PairState.Failed("Connection timed out after 5s"),
      name = "Raghav-PC",
      onBack = {},
      onRetry = {},
      onDone = {},
    )
  }
}

@Composable
private fun Waiting(code: String) {
  Body(stringResource(Res.string.pair_check_code))
  val shown = if (code.length == 6) code.take(3) + " " + code.drop(3) else code
  val auroraTime = remember { mutableFloatStateOf(0f) }
  GlassPanel(
    shape = MaterialTheme.shapes.extraLarge,
    hue = EnergyHue.Aqua,
    glow = { 0.70f },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(
      Modifier.fillMaxWidth()
        .aurora(
          hue = { EnergyHue.Aqua },
          shape = AuroraShape.ARC,
          time = auroraTime,
          gain = { 0.42f },
        )
        .padding(vertical = 26.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        shown,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        letterSpacing = 6.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { contentDescription = code.toList().joinToString(" ") },
      )
    }
  }
  DelayedLoadingIndicator(size = 36.dp)
  Body(stringResource(Res.string.pair_waiting))
  Text(
    stringResource(Res.string.pair_dashboard_hint),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
}

@Composable
private fun Failed(text: String, onRetry: () -> Unit) {
  Outcome(ok = false, text = text)
  Action(stringResource(Res.string.action_try_again), EnergyHue.Aqua, onRetry)
}

@Composable
private fun Outcome(ok: Boolean, text: String) {
  val hue = if (ok) EnergyHue.Emerald else EnergyHue.Coral
  EnergyIcon(
    painter = painterResource(if (ok) Res.drawable.ic_check_circle else Res.drawable.ic_error),
    hue = hue,
    onKey = false,
    size = 52.dp,
  )
  Body(text)
}

@Composable
private fun Body(text: String) {
  Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
}

@Composable
private fun Action(text: String, hue: EnergyHue, onClick: () -> Unit) {
  EnergyButton(
    onClick = onClick,
    hue = hue,
    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
  ) {
    Text(text, fontWeight = FontWeight.SemiBold)
  }
}
