@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.phonebackup.shared.backup.data.Transfer
import io.github.raghavsatyadev.phonebackup.shared.resources.*
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val WIDE_BENTO_MAX = 1040.dp

@Composable
fun TransferRoute(viewModel: TransferViewModel, actions: TransferActions, onBack: () -> Unit) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  TransferContent(state, actions, onBack)
}

/**
 * Stateless Borealis backup detail screen: hero glass progress panel, multi-hue Bento KPI tiles,
 * gradient-filled throughput chart, and failed/activity rows.
 */
@Composable
fun TransferContent(
  state: TransferUiState,
  actions: TransferActions,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val stageHue =
    when (state.transfer?.status) {
      Transfer.STATUS_COMPLETED -> EnergyHue.Emerald
      Transfer.STATUS_FAILED -> EnergyHue.Coral
      else -> EnergyHue.Aqua
    }
  EnergyScaffold(
    modifier = modifier,
    topBar = {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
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
          stringResource(Res.string.backup_transfer_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
    },
  ) { padding ->
    Box(Modifier.fillMaxSize()) {
      StageLight(hue = { stageHue }, gain = { 0.30f })
      val transfer = state.transfer
      if (transfer == null) {
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
          Text(
            stringResource(Res.string.backup_transfer_gone),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        return@Box
      }
      BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
        val wide = maxWidth >= 840.dp
        val headerMax = if (wide) WIDE_BENTO_MAX else TRANSFER_SINGLE_COLUMN_MAX
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          item(key = "hero") {
            GlassPanel(
              modifier = Modifier.widthIn(max = headerMax).fillMaxWidth(),
              shape = MaterialTheme.shapes.large,
              hue = stageHue,
              glow = { if (transfer.isActive) 0.55f else 0.25f },
            ) {
              Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TransferSummary(transfer)
                TransferControls(transfer, actions, onOpen = null)
              }
            }
          }
          item(key = "bento-metrics") {
            TransferMetricsBento(
              transfer = transfer,
              speeds = state.speeds,
              wide = wide,
              modifier = Modifier.widthIn(max = headerMax).fillMaxWidth(),
            )
          }
          item(key = "speed") {
            GlassPanel(
              modifier = Modifier.widthIn(max = headerMax).fillMaxWidth(),
              shape = MaterialTheme.shapes.large,
            ) {
              Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle(Res.string.backup_speed_title, EnergyHue.Gold)
                SpeedChart(state.speeds)
              }
            }
          }
          if (state.failed.isNotEmpty() || state.failedError != null) {
            item(key = "failed-title") { SectionTitleRow(Res.string.backup_failed_title, transfer) }
            state.failedError?.let { err ->
              item(key = "failed-error") {
                Text(
                  err,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.widthIn(max = TRANSFER_SINGLE_COLUMN_MAX).fillMaxWidth(),
                )
              }
            }
            items(state.failed, key = { "f-" + it.remotePath }, contentType = { "failed" }) {
              FailedRow(it)
            }
          }
          item(key = "log-title") {
            Box(
              Modifier.widthIn(max = TRANSFER_SINGLE_COLUMN_MAX).fillMaxWidth().padding(top = 4.dp)
            ) {
              SectionTitle(Res.string.backup_log_title, EnergyHue.Aqua)
            }
          }
          if (transfer.recentLogs.isEmpty()) {
            item(key = "log-empty") {
              Box(Modifier.widthIn(max = TRANSFER_SINGLE_COLUMN_MAX).fillMaxWidth()) {
                Text(
                  stringResource(Res.string.backup_log_empty),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          items(
            transfer.recentLogs.asReversed(),
            key = { "l-" + it.time + it.remotePath + it.status },
            contentType = { "log" },
          ) {
            LogRow(it)
          }
        }
      }
    }
  }
}

private val NoOpTransferActions =
  TransferActions(onPause = {}, onResume = {}, onCancel = {}, onRetry = {})

private fun previewRunningTransferState() =
  TransferUiState(
    transfer = previewRunningTransfer(),
    speeds =
      persistentListOf(
        18_000_000f,
        24_500_000f,
        31_200_000f,
        45_800_000f,
        41_000_000f,
        38_400_000f,
        47_200_000f,
        42_500_000f,
      ),
    failed = previewFailedItems(),
  )

@Preview(name = "Transfer Running - Light", showBackground = true, widthDp = 960, heightDp = 820)
@Composable
private fun TransferRunningLightPreview() {
  PreviewTheme(dark = false) {
    TransferContent(
      state = previewRunningTransferState(),
      actions = NoOpTransferActions,
      onBack = {},
    )
  }
}

@Preview(
  name = "Transfer Running - Dark",
  showBackground = true,
  widthDp = 960,
  heightDp = 820,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun TransferRunningDarkPreview() {
  PreviewTheme(dark = true) {
    TransferContent(
      state = previewRunningTransferState(),
      actions = NoOpTransferActions,
      onBack = {},
    )
  }
}

@Preview(name = "Transfer Completed", showBackground = true, widthDp = 960, heightDp = 680)
@Composable
private fun TransferCompletedPreview() {
  PreviewTheme(dark = false) {
    TransferContent(
      state = TransferUiState(transfer = previewCompletedTransfer()),
      actions = NoOpTransferActions,
      onBack = {},
    )
  }
}

@Preview(name = "Transfer Missing", showBackground = true, widthDp = 720, heightDp = 480)
@Composable
private fun TransferMissingPreview() {
  PreviewTheme(dark = false) {
    TransferContent(
      state = TransferUiState(transfer = null),
      actions = NoOpTransferActions,
      onBack = {},
    )
  }
}

@Composable
private fun SectionTitle(text: StringResource, hue: EnergyHue = EnergyHue.Aqua) {
  EnergySectionHeader(title = stringResource(text), hue = hue)
}

@Composable
private fun SectionTitleRow(text: StringResource, transfer: Transfer) {
  Box(Modifier.widthIn(max = TRANSFER_SINGLE_COLUMN_MAX).fillMaxWidth()) {
    EnergySectionHeader(
      title = stringResource(text) + " (${transfer.failedFiles})",
      hue = EnergyHue.Coral,
    )
  }
}
