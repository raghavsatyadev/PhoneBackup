package io.github.raghavsatyadev.phonebackup.desktop.server

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.AppTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties

/** "Allow this phone to connect?" for the oldest waiting phone, with the code it shows. */
@Composable
fun PairingDialog(requests: PairingRequests) {
  val pending by requests.pending.collectAsState()
  val request = pending.firstOrNull() ?: return
  PairingDialogContent(
    request = request,
    onAllow = { requests.decide(request.id, allow = true) },
    onDeny = { requests.decide(request.id, allow = false) },
  )
}

/** Stateless pairing approval dialog showing the requesting phone's name, IP, and 6-digit code. */
@Composable
fun PairingDialogContent(
  request: PairRequest,
  onAllow: () -> Unit,
  onDeny: () -> Unit,
  onDismiss: () -> Unit = {},
) {
  AlertDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
      properties =
        DialogProperties(
          usePlatformDefaultWidth = false,
          dismissOnBackPress = false,
          dismissOnClickOutside = false,
        ),
    onDismissRequest = onDismiss,
    title = { Text("Allow this phone to connect?") },
    text = {
      Column {
        Text("${request.name.ifBlank { "A phone" }} (${request.ip}) wants to send photos to this PC.")
        Spacer(Modifier.height(16.dp))
        Text("Check the phone shows this code:")
        Text(
          request.code,
          style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Monospace),
        )
      }
    },
    confirmButton = { TextButton(onClick = onAllow) { Text("Allow") } },
    dismissButton = { TextButton(onClick = onDeny) { Text("Deny") } },
  )
}

private val samplePairingRequest =
  PairRequest(id = "pair-1", name = "Pixel 9 Pro", code = "428 913", ip = "192.168.1.42")

@Preview(name = "Pairing Dialog - Light", showBackground = true, widthDp = 480, heightDp = 360)
@Composable
private fun PairingDialogLightPreview() {
  AppTheme(dark = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Box(Modifier.fillMaxSize()) {
        PairingDialogContent(request = samplePairingRequest, onAllow = {}, onDeny = {})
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
        PairingDialogContent(request = samplePairingRequest, onAllow = {}, onDeny = {})
      }
    }
  }
}
