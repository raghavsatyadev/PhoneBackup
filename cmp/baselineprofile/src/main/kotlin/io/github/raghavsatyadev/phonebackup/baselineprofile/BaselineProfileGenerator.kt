package io.github.raghavsatyadev.phonebackup.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the app's profiles: a startup profile (also used for the DEX layout) that covers cold
 * start and the manifest's other entry points, and a baseline profile that adds three user
 * journeys. No PC is needed: the empty states and the settings screens exercise the same code.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
  @get:Rule val rule = BaselineProfileRule()

  /** Filled in as each scale is changed, so [tearDown] restores even a partly finished [setUp]. */
  private val savedScales = mutableMapOf<String, String>()

  /**
   * Short UiAutomator waits and no device animations for the run: the app's looping decorations
   * stand still, so a software-rendered emulator stays responsive to UiAutomation.
   */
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

  @Test
  fun generateStartupProfile() {
    val packageName = benchmarkTargetPackageName()
    rule.collect(
      packageName = packageName,
      includeInStartupProfile = true,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      grantPermissions(packageName)
      coldStart(packageName)
      launchEntryPoints(packageName)
      pressHome()
    }
  }

  @Test
  fun generateBaselineProfile() {
    val packageName = benchmarkTargetPackageName()
    rule.collect(
      packageName = packageName,
      includeInStartupProfile = false,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      grantPermissions(packageName)
      coldStart(packageName)
      shareTabJourney(packageName)
      libraryTabJourney()
      pcSettingsJourney(packageName)
      pressHome()
    }
  }

  /** Journey 1: the Share tab, its form and the date/PC pickers. */
  private fun MacrobenchmarkScope.shareTabJourney(packageName: String) {
    clickOptional("Share")
    scrollDownAndUp()
    clickOptional("Choose PC|Send to")
    backAndWait(packageName)
  }

  /** Journey 2: the Library tab and its grids. */
  private fun MacrobenchmarkScope.libraryTabJourney() {
    clickOptional("Library")
    scrollDownAndUp()
    clickOptional("Tags|People|Albums")
    scrollDownAndUp()
  }

  /** Journey 3: the PCs list and the theme/about settings. */
  private fun MacrobenchmarkScope.pcSettingsJourney(packageName: String) {
    if (clickOptional("Settings|PCs")) {
      scrollDownAndUp()
      clickOptional("Theme|Dark|Light")
      scrollDownAndUp()
      backAndWait(packageName)
    }
  }
}
