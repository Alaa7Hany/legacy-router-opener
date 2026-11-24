package com.alaa.legacyrouteropener.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import java.io.File
import java.util.Properties

class ReleaseSigningConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.withPlugin("com.android.application") {
            val credentials = resolveCredentials(target) ?: return@withPlugin

            extensions.configure<ApplicationExtension> {
                val releaseSigningConfig = signingConfigs.create(RELEASE_SIGNING_CONFIG_NAME) {
                    storeFile = credentials.storeFile
                    storePassword = credentials.storePassword
                    keyAlias = credentials.keyAlias
                    keyPassword = credentials.keyPassword
                }

                buildTypes.named(RELEASE_BUILD_TYPE_NAME) {
                    signingConfig = releaseSigningConfig
                }
            }
        }
    }

    private fun resolveCredentials(project: Project): ReleaseSigningCredentials? {
        val localProperties = loadLocalProperties(project)
        fun readProperty(name: String): String? =
            System.getenv(name)?.takeIf { it.isNotBlank() }
                ?: localProperties.getProperty(name)?.takeIf { it.isNotBlank() }

        val storePath = readProperty(ENV_STORE_FILE) ?: return null
        val storePassword = readProperty(ENV_STORE_PASSWORD) ?: return null
        val keyAlias = readProperty(ENV_KEY_ALIAS) ?: return null
        val keyPassword = readProperty(ENV_KEY_PASSWORD) ?: return null

        val rawStoreFile = File(storePath)
        val storeFile = if (rawStoreFile.isAbsolute) rawStoreFile else project.rootProject.file(storePath)
        if (!storeFile.isFile) return null

        return ReleaseSigningCredentials(
            storeFile = storeFile,
            storePassword = storePassword,
            keyAlias = keyAlias,
            keyPassword = keyPassword,
        )
    }

    private fun loadLocalProperties(project: Project): Properties = Properties().apply {
        val file = project.rootProject.file("local.properties")
        if (file.isFile) {
            file.inputStream().use(::load)
        }
    }

    private data class ReleaseSigningCredentials(
        val storeFile: File,
        val storePassword: String,
        val keyAlias: String,
        val keyPassword: String,
    )

    private companion object {
        const val RELEASE_SIGNING_CONFIG_NAME = "release"
        const val RELEASE_BUILD_TYPE_NAME = "release"
        const val ENV_STORE_FILE = "RELEASE_STORE_FILE"
        const val ENV_STORE_PASSWORD = "RELEASE_STORE_PASSWORD"
        const val ENV_KEY_ALIAS = "RELEASE_KEY_ALIAS"
        const val ENV_KEY_PASSWORD = "RELEASE_KEY_PASSWORD"
    }
}
