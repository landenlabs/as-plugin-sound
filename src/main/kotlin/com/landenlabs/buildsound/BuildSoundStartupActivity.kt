// ----------------------------------------------------------------------
// Copyright (c) 2026 LanDen Labs - Dennis Lang
// https://landenlabs.com
// ----------------------------------------------------------------------
package com.landenlabs.buildsound

import com.android.tools.idea.projectsystem.ProjectSystemBuildManager
import com.android.tools.idea.projectsystem.ProjectSystemService
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

/**
 * Registers a [ProjectSystemBuildManager.BuildListener], the API Android Studio uses
 * internally to signal build completion for every entry point (Make, Run/Debug,
 * Build APK, Rebuild). The generic platform `ProjectTaskListener` only fires for
 * JPS "Make Project" style builds, not for the Gradle invocations that back the
 * green Run button, so it stays silent on those builds.
 */
class BuildSoundStartupActivity : ProjectActivity {

    override suspend fun execute(project: Project) {
        // Never let the welcome balloon stop the build listener from registering.
        runCatching { WelcomeNotifier.showIfNewVersion(project) }

        val buildManager = ProjectSystemService.getInstance(project).getProjectSystem().getBuildManager()
        buildManager.addBuildListener(project, object : ProjectSystemBuildManager.BuildListener {
            // Override every method explicitly. If any were left to the interface default,
            // Kotlin would compile a call into BuildListener$DefaultImpls, a class that exists
            // only in our compile-time stub (the real Android plugin uses JVM default methods),
            // causing NoClassDefFoundError at runtime and a Plugin Verifier rejection.
            override fun buildStarted(mode: ProjectSystemBuildManager.BuildMode) {}

            override fun beforeBuildCompleted(result: ProjectSystemBuildManager.BuildResult) {}

            override fun buildCompleted(result: ProjectSystemBuildManager.BuildResult) {
                val state = BuildSoundSettings.getInstance().state
                if (!state.enabled) return
                when (result.status) {
                    ProjectSystemBuildManager.BuildStatus.SUCCESS ->
                        if (state.playOnSuccess) SoundPlayer.playSuccessSound(state)
                    ProjectSystemBuildManager.BuildStatus.FAILED ->
                        if (state.playOnFailure) SoundPlayer.playFailureSound(state)
                    else -> Unit
                }
            }
        })
    }
}
