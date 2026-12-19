package io.github.raghavsatyadev.phonebackup.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

actual val isDesktop: Boolean = true

/** Words in the names of adapters a phone can never reach: virtual machines, containers and VPNs. */
private val VIRTUAL_ADAPTERS =
  listOf("hyper-v", "vethernet", "wsl", "virtualbox", "vmware", "docker", "vpn", "tap-", "wintun", "wireguard")

private fun NetworkInterface.isVirtualAdapter(): Boolean {
  val label = "$name $displayName".lowercase()
  return VIRTUAL_ADAPTERS.any { it in label }
}

/** The address this PC uses to reach its router. Connecting a UDP socket sends nothing. */
private fun routedAddress(): InetAddress? =
  runCatching {
      DatagramSocket().use { socket ->
        socket.connect(InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8)), 53)
        socket.localAddress
      }
    }
    .getOrNull()

actual fun localLanServerAddress(port: Int): String? =
  runCatching {
      val candidates =
        NetworkInterface.getNetworkInterfaces()
          ?.toList()
          .orEmpty()
          .filter { iface ->
            runCatching { iface.isUp && !iface.isLoopback && !iface.isVirtual && !iface.isPointToPoint && !iface.isVirtualAdapter() }
              .getOrDefault(false)
          }
          .flatMap { iface -> iface.inetAddresses.toList() }
          .filterIsInstance<Inet4Address>()
          .filter { addr -> !addr.isLoopbackAddress && !addr.isLinkLocalAddress }
      val routed = routedAddress()
      val preferred =
        candidates.firstOrNull { it == routed }
          ?: candidates.firstOrNull { it.isSiteLocalAddress }
          ?: candidates.firstOrNull()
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

actual fun folderFreeSpaceBytes(path: String): Long? {
  if (path.isBlank()) return null
  return runCatching {
      var dir: File? = File(path).absoluteFile
      while (dir != null && !dir.exists()) dir = dir.parentFile
      dir?.usableSpace?.takeIf { it > 0L }
    }
    .getOrNull()
}
