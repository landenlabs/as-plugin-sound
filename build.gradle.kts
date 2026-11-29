plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "1.9.25"
    id("org.jetbrains.intellij") version "1.17.4"
}

group   = "com.landenlabs"
// Single source of truth is the VERSION file at repo root; set-version.bash /
// set-version.ps1 rewrite it (and README's <!-- VERSION --> marker) together.
version = file("VERSION").readText().trim()

repositories {
    mavenCentral()
}

// Compile-time-only stubs for com.android.tools.idea.projectsystem.* (see
// stubs/kotlin). Android Studio's own "org.jetbrains.android" plugin supplies
// the real classes at runtime (declared as a <depends> in plugin.xml); these
// sources share the main compile classpath but are excluded from the built
// jar below, so they never ship (and can't shadow the real classes at runtime).
sourceSets {
    main {
        kotlin.srcDir("stubs/kotlin")
    }
}

tasks.jar {
    exclude("com/android/**")
}

intellij {
    version.set("2024.1")
    type.set("IC")          // IntelliJ Community; switch to "AI" to sandbox inside Android Studio
    plugins.set(listOf())
    updateSinceUntilBuild.set(false)
}

kotlin {
    jvmToolchain(17)
    // Kotlin stdlib is kept out of the plugin zip by kotlin.stdlib.default.dependency=false
    // in gradle.properties — IntelliJ Platform / Android Studio ships its own.
}

tasks {
    patchPluginXml {
        sinceBuild.set("241")
        untilBuild.set("")
    }
    // instrumentCode relies on a JAR removed in IntelliJ 2024.1+; disable it.
    // (Only affects Java null-check bytecode injection — not needed for Kotlin.)
    instrumentCode {
        enabled = false
    }
    // The searchable-options index is built in a headless IntelliJ IC sandbox that lacks
    // the Android plugin, so this plugin never loads there (SEVERE trace + empty jar).
    // Disabling it removes the noise and speeds up the build.
    buildSearchableOptions {
        enabled = false
    }
    // Same checks JetBrains Marketplace runs on upload. Override the IDE list with
    // -PverifierIdes=IC-2024.1.7,AI-2025.1.1.13 (comma separated).
    runPluginVerifier {
        ideVersions.set(
            (findProperty("verifierIdes") as String? ?: "IC-2024.1.7,IC-2025.2.4")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }
        )
    }
}
