package io.github.raghavsatyadev.phonebackup.baselineprofile

import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope

/**
 * Sends the entry points besides the launcher icon to the running app, so their code lands in the
 * startup profile (and near the front of the DEX): the share target for one photo and for several.
 * The launch clears the task, so each recreates MainActivity and runs its share handling in onCreate,
 * just without a process kill each, which kept a slow emulator busy for no extra coverage. An upload's
 * notification and the Settings > PCs deep path reuse MainActivity, whose launch the plain start
 * already covers. The share carries no photo (none is guaranteed on the device); the app still
 * takes the same intent path and shows the Share tab.
 */
internal fun MacrobenchmarkScope.launchEntryPoints(packageName: String) {
  launchInto(packageName) { shareIntent(Intent.ACTION_SEND) }
  launchInto(packageName) { shareIntent(Intent.ACTION_SEND_MULTIPLE) }
}

private fun Intent.shareIntent(shareAction: String) {
  action = shareAction
  type = "image/*"
  addCategory(Intent.CATEGORY_DEFAULT)
}
