import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
  alias(appkit.plugins.kotlin.jvm)
  alias(appkit.plugins.compose.multiplatform)
  alias(appkit.plugins.compose.compiler)
  alias(appkit.plugins.kotlin.serialization)
}

kotlin { jvmToolchain(21) }

dependencies {
  implementation(projects.shared)
  implementation(compose.desktop.currentOs)
  implementation(appkit.bundles.compose.mp)
  implementation(appkit.compose.material3.adaptive.navigation.suite.mp)
  implementation(appkit.bundles.lifecycle.mp)
  implementation(appkit.bundles.navigation.mp)
  implementation(appkit.navigationevent.compose)
  implementation(appkit.kotlinx.coroutines.swing)
  implementation(appkit.kotlinx.serialization.json)
  implementation(appkit.jna.platform)
  implementation(appkit.filekit.dialogs)
  implementation(appkit.bundles.appkit.desktop)
}

// The Go server (the backup engine) rides along in the app's resources (server/), so the app can
// start it. `buildServer` runs `go build` for the host OS first so the app never ships a stale server.
// Compose packs only the host OS's resource folder (windows/, linux/, macos/) into each installer.
val serverDir = rootDir.resolve("../server")
val hostOs = System.getProperty("os.name").lowercase()
val serverOsFolder =
  when {
    hostOs.startsWith("windows") -> "windows"
    hostOs.contains("mac") -> "macos"
    else -> "linux"
  }
val serverBinary = if (serverOsFolder == "windows") "phonebackup.exe" else "phonebackup"
val buildServer by
  tasks.registering(Exec::class) {
    workingDir(serverDir)
    commandLine("go", "build", "-o", serverBinary, ".")
    inputs.files(fileTree(serverDir) { include("**/*.go", "go.mod", "go.sum") })
    outputs.file(serverDir.resolve(serverBinary))
  }
val serverResources = layout.buildDirectory.dir("appResources")
val copyServer by
  tasks.registering(Sync::class) {
    dependsOn(buildServer)
    from(serverDir) {
      include(serverBinary)
      into("$serverOsFolder/server")
    }
    val modelsDir = serverDir.resolve("models")
    if (modelsDir.isDirectory) {
      from(modelsDir) {
        include("*.onnx", "*.dll", "*.so", "*.dylib")
        into("$serverOsFolder/server/models")
      }
    }
    into(serverResources)
  }

tasks.matching { it.name == "prepareAppResources" }.configureEach { dependsOn(copyServer) }
// The packaging tasks do not track app resources, so a new server alone would not repackage.
tasks.matching { it.name.startsWith("createDistributable") || it.name.startsWith("createReleaseDistributable") || it.name.startsWith("package") }.configureEach { inputs.files(copyServer) }

val isDevVariant = providers.gradleProperty("appVariant").orNull.equals("dev", ignoreCase = true)

compose.desktop {
  application {
    mainClass = "io.github.raghavsatyadev.phonebackup.desktop.MainKt"
    jvmArgs("-Dphonebackup.variant=${if (isDevVariant) "dev" else "prod"}")
    // `packageReleaseMsi`: ProGuard only shrinks. No optimization: it emits bytecode that JVM 21+
    // rejects with a VerifyError. Obfuscation stays off: libraries that load classes by name (see
    // proguard-rules.pro) must keep their names.
    buildTypes.release.proguard {
      version.set("7.10.0")
      configurationFiles.from(project.file("proguard-rules.pro"))
      obfuscate.set(false)
      optimize.set(false)
    }
    nativeDistributions {
      targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Dmg, TargetFormat.Deb)
      packageName = if (isDevVariant) "PhoneBackup [D]" else "PhoneBackup"
      packageVersion = libs.versions.versionName.get()
      // java.management: the startup-time log (AppKit StartupLog).
      modules("java.management")
      appResourcesRootDir.set(serverResources)
      macOS {
        bundleID =
          if (isDevVariant) "${libs.versions.appId.get()}.debug"
          else libs.versions.appId.get()
      }
      linux {
        packageName = if (isDevVariant) "phonebackup-debug" else "phonebackup"
      }
      windows {
        iconFile.set(project.file("icon.ico"))
        menuGroup = if (isDevVariant) "PhoneBackup [D]" else "PhoneBackup"
        shortcut = true
        perUserInstall = true
        upgradeUuid =
          if (isDevVariant) "a3c6e1b4-0d5f-4a9c-9e3b-4f8d7a0c5e03"
          else "5b0f3f7e-8a51-4c8e-9a4e-2f6c0d7b1a93"
      }
    }
  }
}

/**
 * ProGuard cannot read the Kotlin 2.5 stdlib's metadata yet. It only reads metadata when
 * `kotlin.Metadata` is kept, and Compose's default rules keep all of `kotlin.**`, so the release
 * build uses a copy of those rules without it. Same fix as JobFinder and SCUS.
 */
val composeRulesWithoutMetadata by tasks.registering {
  val unpacked =
    tasks.named("unpackDefaultComposeDesktopJvmApplicationResources").map {
      it.outputs.files.asFileTree.matching { include("**/default-compose-desktop-rules.pro") }
    }
  val out = layout.buildDirectory.file("compose/proguard/compose-rules.pro")
  inputs.files(unpacked)
  outputs.file(out)
  doLast {
    val original = unpacked.get().singleFile
    val text = original.readText()
    val keepKotlin = "-keep class kotlin.** { *; }"
    check(keepKotlin in text) { "Compose's ProGuard rules changed: recheck $original" }
    out.get().asFile.writeText(text.replace(keepKotlin, "-keep class !kotlin.Metadata,kotlin.** { *; }"))
  }
}

// After the Compose plugin, which sets its own rules file in afterEvaluate.
afterEvaluate {
  tasks.withType<org.jetbrains.compose.desktop.application.tasks.AbstractProguardTask>().configureEach {
    defaultComposeRulesFile.set(composeRulesWithoutMetadata.map { RegularFile { it.outputs.files.singleFile } })
  }
}

extra["msixAppName"] = if (isDevVariant) "PhoneBackup [D]" else "PhoneBackup"
extra["msixVersion"] = libs.versions.versionName.get()
apply(from = "msix.gradle.kts")

apply(from = "msi-ui.gradle.kts")
