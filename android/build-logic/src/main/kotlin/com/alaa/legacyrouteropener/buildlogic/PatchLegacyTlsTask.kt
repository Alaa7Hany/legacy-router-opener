package com.alaa.legacyrouteropener.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@CacheableTask
abstract class PatchLegacyTlsTask : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val sourceJars: ConfigurableFileCollection

    @get:OutputFile
    abstract val outputJar: RegularFileProperty

    @TaskAction
    fun patch() {
        val inputFile = sourceJars.singleFile
        val outputFile = outputJar.get().asFile
        outputFile.parentFile.mkdirs()

        ZipFile(inputFile).use { source ->
            ZipOutputStream(outputFile.outputStream().buffered()).use { target ->
                var patched = 0
                source.entries().asSequence().forEach { entry ->
                    // The source signature covers the unmodified archive.
                    if (SIGNATURE_ENTRY_REGEX.matches(entry.name)) {
                        return@forEach
                    }
                    target.putNextEntry(ZipEntry(entry.name).apply { time = 0 })
                    source.getInputStream(entry).use { content ->
                        if (entry.name.endsWith(TLS_UTILS_CLASS_SUFFIX)) {
                            target.write(BouncyCastleRc4Patcher.restoreLegacyRsaRc4Mappings(content.readBytes()))
                            patched++
                        } else {
                            content.copyTo(target)
                        }
                    }
                    target.closeEntry()
                }
                check(patched == EXPECTED_TLS_UTILS_COUNT) {
                    "Expected base and Java 9 TlsUtils classes in Bouncy Castle 1.78.1, but patched $patched"
                }
            }
        }
    }

    private companion object {
        val SIGNATURE_ENTRY_REGEX = Regex("META-INF/[^/]+\\.(SF|DSA|RSA|EC)", RegexOption.IGNORE_CASE)
        const val TLS_UTILS_CLASS_SUFFIX = "org/bouncycastle/tls/TlsUtils.class"
        const val EXPECTED_TLS_UTILS_COUNT = 2
    }
}
