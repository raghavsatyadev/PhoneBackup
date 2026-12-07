package io.github.raghavsatyadev.phonebackup.baselineprofile

import android.os.Build
import android.util.Log
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

internal const val TARGET_APP_ID = "io.github.raghavsatyadev.phonebackup"
internal const val APP_START_TIMEOUT_MS = 15_000L
internal const val SHORT_WAIT_MS = 1_500L
internal const val SETTLE_MS = 900L

/**
 * UiAutomator's idle wait gives up after this long. A screen that keeps drawing (a looping
 * animation on a software-rendered emulator) never goes idle; the default 10 s wait per query used
 * to stall the run until the instrumentation died.
 */
private const val IDLE_TIMEOUT_MS = 500L
private const val SELECTOR_TIMEOUT_MS = 1_000L

private const val TAG = "BenchmarkSupport"

/** The global animation scales; set to 0 for the run so nothing on screen loops. */
private val ANIMATION_SCALES =
  listOf("animator_duration_scale", "window_animation_scale", "transition_animation_scale")

/** The installed app's id: the Dev flavor has a `.debug` suffix, so the build passes it in. */
internal fun benchmarkTargetPackageName(): String =
  InstrumentationRegistry.getArguments().getString("targetAppId")?.takeIf { it.isNotBlank() }
    ?: TARGET_APP_ID

/** Short idle and selector waits, so a screen that keeps drawing never stalls a query. */
internal fun configureUiAutomator() {
  Configurator.getInstance().setWaitForIdleTimeout(IDLE_TIMEOUT_MS).setWaitForSelectorTimeout(SELECTOR_TIMEOUT_MS)
}

private fun uiDevice(): UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

/**
 * Turns the device's animations off, recording each old scale in [saved] for [restoreAnimations]
 * before it is changed. The app's looping decorations stand still then, so the emulator's software
 * renderer is not kept busy. Each scale is handled on its own: a failing shell command skips that
 * one, and [saved] still holds every scale already set to 0, so `@After` can put them all back.
 */
internal fun disableAnimations(saved: MutableMap<String, String>) {
  val device = uiDevice()
  ANIMATION_SCALES.forEach { key ->
    runCatching {
      val old = device.executeShellCommand("settings get global $key").trim()
      saved[key] = old
      device.executeShellCommand("settings put global $key 0")
    }
      .onFailure { Log.w(TAG, "Could not disable $key", it) }
  }
}

/** Puts back the scales [disableAnimations] saved; an unset one goes back to the default 1. */
internal fun restoreAnimations(saved: Map<String, String>) {
  val device = uiDevice()
  saved.forEach { (key, old) ->
    val value = old.takeUnless { it.isBlank() || it == "null" } ?: "1"
    runCatching { device.executeShellCommand("settings put global $key $value") }
      .onFailure { Log.w(TAG, "Could not restore $key", it) }
  }
}

/**
 * Grants what the app asks for at start, so no permission dialog covers the flow. Only the ones the
 * device's API level has: `pm grant` of an unknown permission just prints an error.
 */
internal fun MacrobenchmarkScope.grantPermissions(packageName: String) {
  buildList {
    if (Build.VERSION.SDK_INT >= 33) add("android.permission.POST_NOTIFICATIONS")
    if (Build.VERSION.SDK_INT >= 37) add("android.permission.ACCESS_LOCAL_NETWORK")
  }
    .forEach { permission ->
      val out = device.executeShellCommand("pm grant $packageName $permission").trim()
      if (out.isNotEmpty()) Log.w(TAG, "pm grant $permission: $out")
    }
}

/** A cold start: the rule has already stopped the app between iterations, so only Home first. */
internal fun MacrobenchmarkScope.coldStart(packageName: String) {
  pressHome()
  startActivityAndWait()
  waitForPackage(packageName)
  settle()
}

/** Launches [configure]'s intent into the running process: the activity is recreated, no kill. */
internal fun MacrobenchmarkScope.launchInto(packageName: String, configure: android.content.Intent.() -> Unit) {
  startActivityAndWait { intent -> intent.configure() }
  waitForPackage(packageName)
  settle()
}

internal fun MacrobenchmarkScope.waitForPackage(packageName: String) {
  check(device.wait(Until.hasObject(By.pkg(packageName).depth(0)), APP_START_TIMEOUT_MS)) {
    "Timed out waiting for $packageName to show a UI"
  }
}

internal fun MacrobenchmarkScope.settle(delayMs: Long = SETTLE_MS) {
  device.waitForIdle(IDLE_TIMEOUT_MS)
  Thread.sleep(delayMs)
}

private fun pattern(alternatives: String): Pattern =
  Pattern.compile(".*($alternatives).*", Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)

/** Clicks the first element whose text or description matches; false when none shows up. */
internal fun MacrobenchmarkScope.clickOptional(alternatives: String, timeoutMs: Long = SHORT_WAIT_MS): Boolean {
  val p = pattern(alternatives)
  val selector =
    when {
      device.wait(Until.hasObject(By.text(p)), timeoutMs) -> By.text(p)
      device.wait(Until.hasObject(By.desc(p)), timeoutMs) -> By.desc(p)
      else -> null
    }
  if (selector == null || !onFresh(selector) { it.click() }) {
    Log.w(TAG, "Not found: $alternatives")
    return false
  }
  settle()
  return true
}

/**
 * Finds the object afresh for every try: a recomposition or screen change between the find and the
 * gesture leaves a held UiObject2 stale. False when nothing matches.
 */
internal fun MacrobenchmarkScope.onFresh(selector: BySelector, action: (UiObject2) -> Unit): Boolean {
  repeat(3) {
    val target = device.findObject(selector) ?: return false
    try {
      action(target)
      return true
    } catch (_: StaleObjectException) {
      device.waitForIdle(IDLE_TIMEOUT_MS)
    }
  }
  return false
}

internal fun MacrobenchmarkScope.scrollDownAndUp() {
  val x = device.displayWidth / 2
  val low = (device.displayHeight * 0.75).toInt()
  val high = (device.displayHeight * 0.25).toInt()
  device.swipe(x, low, x, high, 40)
  settle(400L)
  device.swipe(x, high, x, low, 40)
  settle(400L)
}

internal fun MacrobenchmarkScope.backAndWait(packageName: String) {
  device.pressBack()
  settle()
  // Back from the first screen leaves the app; bring it back so the flow continues.
  if (!device.hasObject(By.pkg(packageName).depth(0))) {
    startActivityAndWait()
    waitForPackage(packageName)
    settle()
  }
}
