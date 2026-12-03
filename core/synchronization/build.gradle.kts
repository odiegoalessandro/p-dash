import java.time.Duration
import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    id("pdash.android.library")
    id("pdash.logic-module")
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "dev.personaldashboard.core.synchronization"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(project(":core:model"))
    api(project(":core:database"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    implementation(libs.hilt.android)
    ksp(libs.androidx.hilt.compiler)
    ksp(libs.hilt.compiler)

    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    kspTest(libs.hilt.compiler)
}

tasks.withType<Test>().configureEach {
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(21))
        },
    )
    timeout.set(Duration.ofMinutes(10))
}

// Integration gate (PROJECT_PLAN R1.08). These tests exercise the processor
// against an in-memory Room database and a fake remote port.
val integrationTest = tasks.register<Test>("integrationTest") {
    group = "verification"
    description = "Runs the synchronization engine integration suite."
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
