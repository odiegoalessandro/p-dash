package dev.personaldashboard.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.getByType(LibraryExtension::class.java).apply {
                compileSdk = AndroidConfig.COMPILE_SDK
                defaultConfig {
                    minSdk = AndroidConfig.MIN_SDK
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_11
                    targetCompatibility = JavaVersion.VERSION_11
                }
                lint {
                    abortOnError = true
                }
            }
            configureDetekt()
            configureTestDependencies()
        }
    }
}

internal fun Project.configureTestDependencies() {
    val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
    dependencies.add("testImplementation", libs.findLibrary("junit").get())
    dependencies.add("androidTestImplementation", libs.findLibrary("androidx-junit").get())
    dependencies.add("androidTestImplementation", libs.findLibrary("androidx-espresso-core").get())
}
