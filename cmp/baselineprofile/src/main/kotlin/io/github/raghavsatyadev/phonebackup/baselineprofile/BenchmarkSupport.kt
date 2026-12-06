package io.github.raghavsatyadev.phonebackup.baselineprofile

import android.util.Log
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

internal const val TARGET_APP_ID = "io.github.raghavsatyadev.phonebackup"
internal const val APP_START_TIMEOUT_MS = 15_000L
internal const val SHORT_WAIT_MS = 1_500L
internal const val SETTLE_MS = 900L

private const val TAG = "BenchmarkSupport"

/** The installed app's id: the Dev flavor has a `.debug` suffix, so the build passes it in. */
internal fun benchmarkTargetPackageName(): String =
  InstrumentationRegistry.getArguments().getString("targetAppId")?.takeIf { it.isNotBlank() }
    ?: TARGET_APP_ID

/** Grants what the app asks for at start, so no permission dialog covers the flow. */
internal fun MacrobenchmarkScope.grantPermissions(packageName: String) {
  listOf("android.permission.POST_NOTIFICATIONS", "android.permission.ACCESS_LOCAL_NETWORK")
    .forEach { permission ->
      // A permission the device's API level doesn't have just fails; that is fine.
      runCatching { device.executeShellCommand("pm grant $packageName $permission") }
        .onFailure { Log.w(TAG, "Could not grant $permission", it) }
    }
}

internal fun MacrobenchmarkScope.coldStart(packageName: String, configure: android.content.Intent.() -> Unit = {}) {
  pressHome()
  killProcess()
  startActivityAndWait { intent -> intent.configure() }
  waitForPackage(packageName)
  settle()
}

internal fun MacrobenchmarkScope.waitForPackage(packageName: String) {
  check(device.wait(Until.hasObject(By.pkg(packageName)), APP_START_TIMEOUT_MS)) {
    "Timed out waiting for $packageName to show a UI"
  }
}

internal fun MacrobenchmarkScope.settle(delayMs: Long = SETTLE_MS) {
  device.waitForIdle(3_000L)
  Thread.sleep(delayMs)
}

private fun pattern(alternatives: String): Pattern =
  Pattern.compile(".*($alternatives).*", Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)

/** Clicks the first element whose text or description matches; false when none shows up. */
internal fun MacrobenchmarkScope.clickOptional(alternatives: String, timeoutMs: Long = SHORT_WAIT_MS): Boolean {
  val p = pattern(alternatives)
  val target =
    device.wait(Until.findObject(By.text(p)), timeoutMs) ?: device.wait(Until.findObject(By.desc(p)), timeoutMs)
  if (target == null) {
    Log.w(TAG, "Not found: $alternatives")
    return false
  }
  target.click()
  settle()
  return true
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
  if (!device.hasObject(By.pkg(packageName))) coldStart(packageName)
}
