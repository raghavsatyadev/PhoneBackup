package io.github.raghavsatyadev.phonebackup.shared.ui

import androidx.compose.runtime.Composable

/** True on desktop, where a mouse and keyboard need buttons and shortcuts for touch gestures. */
expect val isDesktop: Boolean

/**
 * Best LAN address (`<ipv4>:<port>`) phones on the same Wi-Fi can use to reach this PC's server,
 * or null on mobile or when no active LAN interface is found.
 */
expect fun localLanServerAddress(port: Int): String?

/** Returns a callback that copies plain text to the system clipboard, reporting whether it worked. */
@Composable expect fun rememberCopyToClipboard(): (String) -> Boolean

/** Available disk space in bytes on the volume holding [path], or null on mobile / unknown paths. */
expect fun folderFreeSpaceBytes(path: String): Long?
