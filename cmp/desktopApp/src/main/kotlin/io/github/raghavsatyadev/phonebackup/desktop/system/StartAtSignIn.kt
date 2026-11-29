package io.github.raghavsatyadev.phonebackup.desktop.system

import com.sun.jna.Platform
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg

/**
 * Start at sign-in was removed (it can't work in the MSIX package). Older builds wrote an HKCU Run
 * value; this deletes it so those installs stop launching at sign-in.
 */
object StartAtSignIn {
  private const val RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run"
  private const val VALUE = "PhoneBackup"

  fun removeOldEntry() {
    if (!Platform.isWindows()) return
    runCatching {
        if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE)) {
          Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE)
        }
      }
      .onFailure { System.err.println("Could not remove the old start at sign-in entry: $it") }
  }
}
