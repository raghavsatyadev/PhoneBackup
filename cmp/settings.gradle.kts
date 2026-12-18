@file:Suppress("UnstableApiUsage")

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    mavenLocal { content { includeGroup("com.github.raghavsatyadev.AppKit") } }
    maven("https://jitpack.io")
  }
  versionCatalogs { create("appkit") { from("com.github.raghavsatyadev.AppKit:catalog:0.2.11") } }
}

rootProject.name = "PhoneBackupShare"

include(":shared", ":androidApp", ":desktopApp", ":baselineprofile")
