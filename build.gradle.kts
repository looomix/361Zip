import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.0.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("org.jetbrains.compose") version "1.7.3"
}

group = "com.looomix.zip361"
version = "1.1.3"

// Keep in sync with Formats.archiveExtensions so the Windows MSI registers every
// archive type 361Zip can open as a file handler.
val archiveExtensions = listOf(
    "zip", "7z", "rar", "tar", "gz", "tgz", "bz2", "tbz2", "xz", "txz", "zst", "lz4", "lz",
    "iso", "cab", "wim", "swm", "arj", "lzh", "lha", "ace", "jar", "war", "apk", "ipa", "xar",
    "cpio", "rpm", "deb", "dmg", "sqlite", "001", "pea", "alz", "egg", "z", "zz"
)

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.add("-Xjdk-release=21")
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")

    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
    }
}

sourceSets {
    main {
        resources.srcDir(layout.buildDirectory.dir("icons"))
    }
}

tasks.register<Exec>("generateIcons") {
    group = "build"
    description = "Generate PNG and ICO application icons from the built-in brand design."
    val script = rootProject.file("scripts/make_icon.py")
    val output = rootProject.file("build/icons")
    onlyIf { script.exists() }
    workingDir = rootProject.projectDir
    val python = if (System.getProperty("os.name").lowercase().contains("win")) "python" else "python3"
    commandLine(python, script.absolutePath, output.absolutePath)
    outputs.dir(output)
}

compose.desktop {
    application {
        mainClass = "com.looomix.zip361.MainKt"

        jvmArgs += listOf("-Dfile.encoding=UTF-8", "-Dawt.useSystemAAFontSettings=on", "-Dswing.aatext=true")

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb)
            packageName = "361Zip"
            packageVersion = "1.1.3"
            description = "361Zip - Fast, secure and clean open-source archiver"
            vendor = "looomix"
            copyright = "Copyright (c) 2026 looomix. MIT License."

            modules("java.desktop", "java.prefs", "java.logging")

            windows {
                menuGroup = "361Zip"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "e6f4f5c0-2d9b-4f0f-9d8d-365a1b2c3d4e"
                iconFile.set(rootProject.layout.buildDirectory.file("icons/icon.ico").get().asFile)
                archiveExtensions.forEach { ext ->
                    fileAssociation("application/octet-stream", ext, "361Zip Archive")
                }
            }

            linux {
                // jpackage/Debian package names must start with an ASCII letter;
                // the display/application launcher name remains 361Zip.
                packageName = "zip361"
                menuGroup = "Utility"
                shortcut = true
                iconFile.set(rootProject.layout.buildDirectory.file("icons/icon.png").get().asFile)
            }
        }
    }
}

tasks.named("processResources") {
    dependsOn("generateIcons")
}

tasks.matching { it.name == "run" }.configureEach {
    dependsOn("generateIcons")
}

// Ensure icons exist before jpackage runs.
tasks.matching {
    it.name.startsWith("package") || it.name.startsWith("createDistributable") || it.name.startsWith("runDistributable")
}.configureEach {
    dependsOn("generateIcons")
}