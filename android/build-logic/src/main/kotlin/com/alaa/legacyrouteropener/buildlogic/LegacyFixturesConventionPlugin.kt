package com.alaa.legacyrouteropener.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register

class LegacyFixturesConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.withPlugin("com.android.application") {
            tasks.register<JavaExec>(FIXTURES_TASK_NAME) {
                group = "verification"
                description = "Starts loopback legacy HTTPS fixtures for device smoke tests over adb reverse."
                val debugTests = tasks.named<Test>("testDebugUnitTest")
                dependsOn("compileDebugUnitTestKotlin")
                classpath = debugTests.get().classpath
                mainClass.set(FIXTURES_MAIN_CLASS)
            }
        }
    }

    private companion object {
        const val FIXTURES_TASK_NAME = "legacyRouterFixtures"
        const val FIXTURES_MAIN_CLASS = "com.alaa.legacyrouteropener.LegacyRouterFixtures"
    }
}
