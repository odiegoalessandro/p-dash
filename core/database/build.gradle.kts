import java.time.Duration
import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    id("pdash.android.library")
    id("pdash.logic-module")
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.jetbrains.kotlin.plugin.serialization)
}

android {
    namespace = "dev.personaldashboard.core.database"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    // MigrationTestHelper reads exported schemas from assets; without this the
    // migration test cannot find the v2 baseline to upgrade from.
    sourceSets.getByName("test") {
        assets.srcDir("$projectDir/schemas")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    api(project(":core:model"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.hilt.android)
    ksp(libs.androidx.room.compiler)
    ksp(libs.hilt.compiler)

    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}

// Robolectric 4.18 supports JDK 21; running its sandbox on the JDK 25 that
// launches Gradle is not supported yet. Pin every JVM test to the same JDK 21
// toolchain that Detekt already uses.
tasks.withType<Test>().configureEach {
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(21))
        },
    )
    timeout.set(Duration.ofMinutes(10))
}

// Integration gate (PROJECT_PLAN R1.08). The database integration suite is
// compiled and run by testDebugUnitTest; this task re-runs only the
// integration-classified tests as a named suite the root aggregate can pick up.
val integrationTest = tasks.register<Test>("integrationTest") {
    group = "verification"
    description = "Runs the Room database integration suite."
    useJUnit()
    filter {
        includeTestsMatching("*DatabaseIntegrationTest")
    }
}

afterEvaluate {
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    integrationTest.configure {
        testClassesDirs = unitTest.testClassesDirs
        classpath = unitTest.classpath
        dependsOn(unitTest)
    }
}
