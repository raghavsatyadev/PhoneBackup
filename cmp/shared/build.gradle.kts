import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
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
      implementation(libs.bundles.compose.mp)
      implementation(libs.bundles.lifecycle.mp)
      implementation(libs.coil.compose.mp)
      implementation(libs.coil.network.ktor3)
      implementation(libs.telephoto.zoomable)
      implementation(libs.telephoto.flick)
      implementation(libs.kotlinx.coroutines.core)
      implementation(libs.kotlinx.collections.immutable)
      implementation(libs.kotlinx.datetime)
      implementation(libs.kotlinx.serialization.json)
      implementation(libs.ktor.client.core)
      // Sample mode: an in-memory fake PC behind the same HTTP client (no network).
      implementation(libs.ktor.client.mock)
      api(libs.koin.core)
      // AppKit: opt-in local diagnostics, theme, shared UI, settings transfer and the update API.
      // api so the app modules can initialize and host them.
      api(appkit.bundles.appkit.diagnostics)
      api(appkit.bundles.appkit.theme)
      api(appkit.bundles.appkit.ui)
      api(appkit.appkit.settings.transfer)
      api(appkit.appkit.sample.mode)
      api(appkit.bundles.appkit.updater.play.clean)
      implementation(libs.koin.compose)
      implementation(libs.koin.compose.viewmodel)
      implementation(libs.koin.compose.navigation3)
    }
    androidMain.dependencies {
      implementation(libs.ktor.client.okhttp)
      implementation(libs.compose.activity)
      implementation(libs.androidx.exifinterface)
      implementation(libs.androidx.core)
      implementation(libs.kotlinx.coroutines.android)
      // Navigation 3 1.3 (deferred predictive back) and Compose Animation 1.14 (SeekToTarget shared
      // bounds) on Android only; desktop stays on the JetBrains 1.2 port from commonMain.
      implementation(libs.navigation3.ui)
      implementation(libs.navigation3.runtime)
      implementation(libs.lifecycle.viewmodel.navigation3)
      implementation(libs.compose.animation)
    }
    val desktopMain by getting {
      dependencies {
        implementation(libs.ktor.client.okhttp)
        implementation(libs.kotlinx.coroutines.swing)
      }
    }
    commonTest.dependencies {
      implementation(libs.kotlin.test)
      implementation(libs.kotlinx.coroutines.test)
    }
  }
}

compose.resources {
  publicResClass = false
  packageOfResClass = "io.github.raghavsatyadev.phonebackup.shared.resources"
}
