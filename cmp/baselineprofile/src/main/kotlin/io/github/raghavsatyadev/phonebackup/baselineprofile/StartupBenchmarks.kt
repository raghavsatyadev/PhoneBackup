package io.github.raghavsatyadev.phonebackup.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Cold-start time without and with the baseline profile. */
@RunWith(AndroidJUnit4::class)
class StartupBenchmarks {
  @get:Rule val benchmarkRule = MacrobenchmarkRule()

  /** Filled in as each scale is changed, so [tearDown] restores even a partly finished [setUp]. */
  private val savedScales = mutableMapOf<String, String>()

  /** No device animations, as in [BaselineProfileGenerator]: looping decorations stand still. */
  @Before
  fun setUp() {
    configureUiAutomator()
    savedScales.clear()
    disableAnimations(savedScales)
  }

  @After
  fun tearDown() {
    restoreAnimations(savedScales)
    savedScales.clear()
  }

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
