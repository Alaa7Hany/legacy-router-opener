package com.alaa.legacyrouteropener.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register

class LegacyTlsConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        val legacyTlsArtifact = configurations.create("legacyTlsArtifact") {
            isTransitive = false
            isCanBeConsumed = false
        }

        val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
        val bctls = libs.findLibrary("bouncycastle-bctls").orElseThrow {
            IllegalStateException("Missing 'bouncycastle-bctls' library in libs version catalog")
        }
        dependencies.add(legacyTlsArtifact.name, bctls)

        val patchLegacyTls = tasks.register<PatchLegacyTlsTask>("patchLegacyTls") {
            group = "build"
            description = "Patches Bouncy Castle bctls to restore legacy RSA/RC4 cipher suite mappings."
            sourceJars.from(legacyTlsArtifact)
            outputJar.set(layout.buildDirectory.file(PATCHED_JAR_RELATIVE_PATH))
        }

        pluginManager.withPlugin("com.android.application") {
            dependencies.add(
                "implementation",
                files(patchLegacyTls.flatMap { it.outputJar }),
            )
        }
    }

    private companion object {
        const val PATCHED_JAR_RELATIVE_PATH = "patched-libraries/bctls-legacy-1.78.1.jar"
    }
}
