plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.api)
    implementation(libs.asm)
}

gradlePlugin {
    plugins {
        register("legacyTls") {
            id = "legacyrouter.legacy-tls"
            implementationClass = "com.alaa.legacyrouteropener.buildlogic.LegacyTlsConventionPlugin"
        }
        register("releaseSigning") {
            id = "legacyrouter.release-signing"
            implementationClass = "com.alaa.legacyrouteropener.buildlogic.ReleaseSigningConventionPlugin"
        }
        register("legacyFixtures") {
            id = "legacyrouter.fixtures"
            implementationClass = "com.alaa.legacyrouteropener.buildlogic.LegacyFixturesConventionPlugin"
        }
    }
}
