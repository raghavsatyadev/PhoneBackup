package io.github.raghavsatyadev.phonebackup.desktop

import java.lang.management.ManagementFactory

/** Logs the cold-start time: JVM start to the first composed window content. */
internal object StartupLog {
  private var reported = false

  fun firstContentComposed() {
    if (reported) return
    reported = true
    // java.management is a runtime module the packaged app adds (build.gradle.kts); if it is
    // missing the log is skipped rather than failing the launch.
    val startMillis = runCatching { ManagementFactory.getRuntimeMXBean().startTime }.getOrNull() ?: return
    val elapsed = System.currentTimeMillis() - startMillis
    System.getLogger("PhoneBackup").log(
      System.Logger.Level.INFO,
      "Startup: first content composed ${elapsed}ms after JVM start",
    )
  }
}
