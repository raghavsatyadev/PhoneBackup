package io.github.raghavsatyadev.phonebackup.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.net.Inet4Address
import java.net.NetworkInterface

actual val isDesktop: Boolean = true

actual fun localLanServerAddress(port: Int): String? =
  runCatching {
      val candidates =
        NetworkInterface.getNetworkInterfaces()
          ?.toList()
          .orEmpty()
          .filter { iface ->
            runCatching { iface.isUp && !iface.isLoopback && !iface.isVirtual && !iface.isPointToPoint }
              .getOrDefault(false)
          }
          .flatMap { iface -> iface.inetAddresses.toList() }
          .filterIsInstance<Inet4Address>()
          .filter { addr -> !addr.isLoopbackAddress && !addr.isLinkLocalAddress }
      val preferred = candidates.firstOrNull { it.isSiteLocalAddress } ?: candidates.firstOrNull()
      preferred?.hostAddress?.let { "$it:$port" }
    }
    .getOrNull()

@Composable
actual fun rememberCopyToClipboard(): (String) -> Boolean =
  remember {
    { text ->
      runCatching {
          Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        }
        .isSuccess
    }
  }
