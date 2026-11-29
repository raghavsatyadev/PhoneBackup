package io.github.raghavsatyadev.phonebackup.shared.ui.servers

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme

@Preview(name = "Waiting - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun PairWaitingLightPreview() {
  PreviewTheme(dark = false) {
    PairContent(state = PairState.Waiting("428913"), name = "Raghav-PC", onBack = {}, onRetry = {}, onDone = {})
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
    PairContent(state = PairState.Waiting("428913"), name = "Raghav-PC", onBack = {}, onRetry = {}, onDone = {})
  }
}

@Preview(name = "Asking", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairAskingPreview() {
  PreviewTheme(dark = false) {
    PairContent(state = PairState.Asking, name = "Raghav-PC", onBack = {}, onRetry = {}, onDone = {})
  }
}

@Preview(name = "Allowed", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairAllowedPreview() {
  PreviewTheme(dark = false) {
    PairContent(state = PairState.Allowed("Raghav-PC"), name = "Raghav-PC", onBack = {}, onRetry = {}, onDone = {})
  }
}

@Preview(name = "Denied", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairDeniedPreview() {
  PreviewTheme(dark = false) {
    PairContent(state = PairState.Denied, name = "Raghav-PC", onBack = {}, onRetry = {}, onDone = {})
  }
}

@Preview(name = "Expired", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun PairExpiredPreview() {
  PreviewTheme(dark = false) {
    PairContent(state = PairState.Expired, name = "Raghav-PC", onBack = {}, onRetry = {}, onDone = {})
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
