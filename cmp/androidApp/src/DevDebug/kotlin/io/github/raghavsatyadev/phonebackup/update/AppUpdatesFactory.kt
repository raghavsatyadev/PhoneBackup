package io.github.raghavsatyadev.phonebackup.update

import android.app.Activity
import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.GitHubReleasesClient
import io.github.raghavsatyadev.appkit.updater.android.AndroidGitHubUpdater
import io.github.raghavsatyadev.phonebackup.BuildConfig

/**
 * Self-update from GitHub Releases. Only DevDebug and GitRelease have this file (and the AppKit
 * installer dependency); every Play variant gets the no-op one, so ProdRelease never ships it.
 */
fun createAppUpdates(context: Context, currentActivity: () -> Activity?): AppUpdates? =
  AndroidGitHubUpdater(
    context = context,
    client = GitHubReleasesClient("raghavsatyadev", "PhoneBackup", "PhoneBackup-Android/${BuildConfig.VERSION_NAME}"),
    currentVersion = BuildConfig.VERSION_NAME,
    currentActivity = currentActivity,
  )
