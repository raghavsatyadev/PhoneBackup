package io.github.raghavsatyadev.phonebackup.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Cold-start time without and with the baseline profile. */
@RunWith(AndroidJUnit4::class)
@LargeTest
class StartupBenchmarks {
  @get:Rule val benchmarkRule = MacrobenchmarkRule()

  @Test fun startupCompilationNone() = startup(CompilationMode.None())

  @Test
  fun startupCompilationBaselineProfiles() =
    startup(CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.UseIfAvailable))

  private fun startup(compilationMode: CompilationMode) {
    val packageName = benchmarkTargetPackageName()
    benchmarkRule.measureRepeated(
      packageName = packageName,
      metrics = listOf(StartupTimingMetric()),
      compilationMode = compilationMode,
      iterations = 7,
      startupMode = StartupMode.COLD,
      setupBlock = {
        grantPermissions(packageName)
        pressHome()
      },
    ) {
      startActivityAndWait()
      waitForPackage(packageName)
    }
  }
}
