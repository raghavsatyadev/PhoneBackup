import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(appkit.plugins.kotlin.multiplatform)
  alias(appkit.plugins.kotlin.multiplatform.library)
  alias(appkit.plugins.compose.multiplatform)
  alias(appkit.plugins.compose.compiler)
  alias(appkit.plugins.kotlin.serialization)
}

kotlin {
  android {
    namespace = libs.versions.sharedNameSpace.get()
    compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    androidResources.enable = true
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    withHostTest {}
  }
  jvm("desktop") { compilerOptions { jvmTarget.set(JvmTarget.JVM_21) } }

  sourceSets {
    commonMain.dependencies {
      implementation(appkit.bundles.compose.mp)
      implementation(appkit.compose.material3.adaptive.navigation.suite.mp)
      implementation(appkit.bundles.lifecycle.mp)
      implementation(appkit.bundles.navigation.mp)
      implementation(appkit.navigationevent.compose)
      implementation(appkit.bundles.coil.mp)
      implementation(libs.telephoto.zoomable)
      implementation(libs.telephoto.flick)
      implementation(appkit.bundles.kotlin)
      implementation(appkit.kotlinx.collections.immutable)
      implementation(appkit.ktor.client.core)
      // Sample mode: an in-memory fake PC behind the same HTTP client (no network).
      implementation(appkit.ktor.client.mock)
      api(appkit.koin.core)
      // AppKit: opt-in local diagnostics, theme, shared UI, settings transfer and the update API.
      // api so the app modules can initialize and host them.
      api(appkit.bundles.appkit.diagnostics)
      api(appkit.bundles.appkit.theme)
      api(appkit.bundles.appkit.energy)
      api(appkit.bundles.appkit.ui)
      api(appkit.appkit.ui.motion)
      api(appkit.appkit.onboarding)
      api(appkit.appkit.settings.transfer)
      api(appkit.appkit.sample.mode)
      api(appkit.bundles.appkit.updater.play.clean)
      implementation(appkit.koin.compose.mp)
      implementation(appkit.koin.compose.viewmodel.mp)
      implementation(appkit.koin.compose.navigation3.mp)
    }
    androidMain.dependencies {
      implementation(appkit.ktor.client.okhttp)
      implementation(appkit.androidx.activity.compose)
      implementation(libs.androidx.exifinterface)
      implementation(appkit.androidx.core.ktx)
      implementation(appkit.kotlinx.coroutines.android)
      // Navigation 3 1.3 (deferred predictive back) and Compose Animation 1.14 (SeekToTarget shared
      // bounds) on Android only; desktop stays on the JetBrains 1.2 port from commonMain.
      implementation(appkit.bundles.navigation)
      implementation(appkit.lifecycle.viewmodel.navigation3)
      implementation(appkit.androidx.compose.animation)
    }
    val desktopMain by getting {
      dependencies {
        implementation(appkit.ktor.client.okhttp)
        implementation(appkit.kotlinx.coroutines.swing)
      }
    }
    commonTest.dependencies {
      implementation(appkit.kotlin.test)
      implementation(appkit.kotlinx.coroutines.test)
    }
  }
}

compose.resources {
  publicResClass = false
  packageOfResClass = "io.github.raghavsatyadev.phonebackup.shared.resources"
}
