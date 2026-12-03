package dev.personaldashboard.buildlogic

import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType

internal fun Project.configureDetekt() {
    pluginManager.apply("io.gitlab.arturbosch.detekt")

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        allRules = false
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        baseline = rootProject.file("config/detekt/baseline.xml")
    }

    val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
    dependencies.add(
        "detektPlugins",
        libs.findLibrary("detekt-formatting").get(),
    )

    // Detekt 1.23.x bundles a Kotlin compiler that cannot run on a JDK newer than
    // the Android toolchain requires, so pin its analysis JVM explicitly.
    val detektJdkHome = extensions.getByType(JavaToolchainService::class.java)
        .launcherFor { languageVersion.set(JavaLanguageVersion.of(AndroidConfig.DETEKT_JDK)) }
        .map { it.metadata.installationPath }

    tasks.withType(Detekt::class.java).configureEach {
        jvmTarget = "11"
        jdkHome.set(detektJdkHome)
    }
}
