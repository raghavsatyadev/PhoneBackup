package io.github.raghavsatyadev.phonebackup.desktop.system

import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.Frame
import java.awt.Window

/**
 * Window state transitions routed through `WM_SYSCOMMAND` on Windows so minimise, maximise and
 * restore keep the native DWM animations.
 */
class WindowMotion(private val window: Window) {
  fun minimize() {
    if (!sysCommand(SC_MINIMIZE)) (window as? Frame)?.extendedState = Frame.ICONIFIED
  }

  fun toggleMaximize() {
    val frame = window as? Frame ?: return
    val maximized = frame.extendedState and Frame.MAXIMIZED_BOTH == Frame.MAXIMIZED_BOTH
    if (!sysCommand(if (maximized) SC_RESTORE else SC_MAXIMIZE)) {
      frame.extendedState = if (maximized) Frame.NORMAL else Frame.MAXIMIZED_BOTH
    }
  }

  private fun sysCommand(command: Int): Boolean {
    val hwnd = handle() ?: return false
    return Api.INSTANCE.PostMessage(hwnd, WM_SYSCOMMAND, WinDef.WPARAM(command.toLong()), null)
  }

  private fun handle(): WinDef.HWND? {
    if (!Platform.isWindows()) return null
    return try {
      if (!window.isDisplayable) window.addNotify()
      WinDef.HWND(Native.getWindowPointer(window))
    } catch (_: Throwable) {
      null
    }
  }

  @Suppress("FunctionName")
  private interface Api : StdCallLibrary {
    fun PostMessage(
      window: WinDef.HWND,
      message: Int,
      wParam: WinDef.WPARAM,
      lParam: WinDef.LPARAM?,
    ): Boolean

    companion object {
      val INSTANCE: Api = Native.load("user32", Api::class.java, W32APIOptions.DEFAULT_OPTIONS)
    }
  }

  private companion object {
    const val WM_SYSCOMMAND = 0x0112
    const val SC_MINIMIZE = 0xF020
    const val SC_MAXIMIZE = 0xF030
    const val SC_RESTORE = 0xF120
  }
}
