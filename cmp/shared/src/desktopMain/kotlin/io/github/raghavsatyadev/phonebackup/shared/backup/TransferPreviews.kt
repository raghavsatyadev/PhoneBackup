package io.github.raghavsatyadev.phonebackup.shared.backup

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlinx.collections.immutable.persistentListOf

private val NoOpTransferActions = TransferActions(onPause = {}, onResume = {}, onCancel = {}, onRetry = {})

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
    TransferContent(state = previewRunningTransferState(), actions = NoOpTransferActions, onBack = {})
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
    TransferContent(state = previewRunningTransferState(), actions = NoOpTransferActions, onBack = {})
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
    TransferContent(state = TransferUiState(transfer = null), actions = NoOpTransferActions, onBack = {})
  }
}
