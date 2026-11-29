package io.github.raghavsatyadev.phonebackup.desktop.server

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme

private val sampleRequest =
  PairRequest(id = "pair-1", name = "Pixel 9 Pro", code = "428 913", ip = "192.168.1.42")

@Preview(name = "Pairing Dialog - Light", showBackground = true, widthDp = 480, heightDp = 360)
@Composable
private fun PairingDialogLightPreview() {
  AppTheme(dark = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Box(Modifier.fillMaxSize()) {
        PairingDialogContent(request = sampleRequest, onAllow = {}, onDeny = {})
      }
    }
  }
}

@Preview(
  name = "Pairing Dialog - Dark",
  showBackground = true,
  widthDp = 480,
  heightDp = 360,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PairingDialogDarkPreview() {
  AppTheme(dark = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Box(Modifier.fillMaxSize()) {
        PairingDialogContent(request = sampleRequest, onAllow = {}, onDeny = {})
      }
    }
  }
}
