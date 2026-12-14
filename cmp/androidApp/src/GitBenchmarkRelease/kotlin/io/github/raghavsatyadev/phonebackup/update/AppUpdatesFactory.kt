package io.github.raghavsatyadev.phonebackup.update

import android.app.Activity
import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates

/** No self-update here: the Play Store (or a profiling build) never downloads APKs itself. */
@Suppress("UNUSED_PARAMETER")
fun createAppUpdates(context: Context, currentActivity: () -> Activity?): AppUpdates? = null
