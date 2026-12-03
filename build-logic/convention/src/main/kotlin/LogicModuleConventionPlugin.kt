package dev.personaldashboard.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

/**
 * Marks a module as a "logic module": it runs on the JVM under unit tests and must
 * meet the coverage threshold required by PROJECT_PLAN R1.09. Applying this plugin to
 * a module is the explicit opt-in that makes the 80% line gate apply to it.
 */
class LogicModuleConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("jacoco")
            configureCoverage()
        }
    }
}

private const val MINIMUM_LINE_COVERAGE = "0.80"

private val COVERAGE_EXCLUDES = listOf(
    "**/R.class",
    "**/R\$*.class",
    "**/BuildConfig.*",
    "**/Manifest*.*",
    // Generated dependency-injection wiring (Dagger/Hilt), not hand-written logic.
    "**/*Factory.*",
    "**/*Factory\$*.*",
    "**/*_MembersInjector.*",
    "**/Hilt_*.*",
    "**/HiltWrapper_*.*",
    "**/hilt_aggregated_deps/**",
    // Generated Room implementations. The DAO contracts, entities and mappers
    // they implement remain measured; the generated bodies are not our code.
    "**/*_Impl.*",
    "**/*_Impl\$*.*",
    // Kotlin/compiler-generated artifacts that carry no hand-written logic:
    // interface default-argument bridges, inlined suspend/lambda bodies (the
    // coroutines Flow operators compile into our package), and when-mappings.
    "**/*\$DefaultImpls.*",
    "**/*\$DefaultImpls\$*.*",
    "**/*\$inlined\$*.*",
    "**/SafeCollector.*",
    "**/SafeCollector\$*.*",
    "**/Emitters.*",
    "**/Emitters\$*.*",
    "**/*\$WhenMappings.*",
)

internal fun Project.configureCoverage() {
    // AGP creates the unit-test tasks after evaluation, so configure them lazily.
    tasks.withType(Test::class.java).configureEach {
        extensions.configure(JacocoTaskExtension::class.java) {
            isIncludeNoLocationClasses = true
            excludes = listOf("jdk.internal.*")
        }
    }

    // AGP 9 emits Kotlin bytecode under intermediates instead of the legacy
    // tmp/kotlin-classes directory, so point JaCoCo at the actual output folders.
    val classFileTree = files(
        layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"),
        layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes"),
    ).asFileTree.matching { exclude(COVERAGE_EXCLUDES) }
    val sourceDirs = files("src/main/kotlin", "src/main/java")
    val executionFile = layout.buildDirectory.file("jacoco/testDebugUnitTest.exec")

    // JaCoCo skips its verification task via its own `onlyIf` when there is no
    // execution data, so a designated module with classes but no tests would pass
    // vacuously. This precondition runs on its own and fails in that case, before
    // coverageVerification can be skipped.
    tasks.register("coveragePrecondition") {
        group = "verification"
        description = "Ensures logic module ${path} has measurable classes and test data."
        dependsOn("testDebugUnitTest")
        doLast {
            val hasClasses = classFileTree.files.any { directory ->
                directory.walkTopDown().any { it.isFile && it.extension == "class" }
            }
            check(hasClasses) {
                "Logic module ${path} has no compiled classes to measure. " +
                    "Remove the pdash.logic-module plugin or add the module's logic."
            }
            check(executionFile.get().asFile.exists()) {
                "Logic module ${path} has compiled classes but produced no JaCoCo execution data. " +
                    "Add tests that exercise the module; the 80% gate cannot be verified without them."
            }
        }
    }

    tasks.register<JacocoReport>("coverageReport") {
        group = "verification"
        description = "Generates the JaCoCo line-coverage report for logic module ${path}."
        dependsOn("testDebugUnitTest")
        classDirectories.setFrom(classFileTree)
        sourceDirectories.setFrom(sourceDirs)
        this.executionData.setFrom(executionFile)
        reports {
            xml.required.set(true)
            html.required.set(true)
        }
    }

    tasks.register<JacocoCoverageVerification>("coverageVerification") {
        group = "verification"
        description = "Enforces ${MINIMUM_LINE_COVERAGE} line coverage for logic module ${path}."
        dependsOn("coveragePrecondition")
        classDirectories.setFrom(classFileTree)
        sourceDirectories.setFrom(sourceDirs)
        this.executionData.setFrom(executionFile)

        violationRules {
            rule {
                limit {
                    counter = "LINE"
                    value = "COVEREDRATIO"
                    minimum = MINIMUM_LINE_COVERAGE.toBigDecimal()
                }
            }
        }
    }

    // The check task is also created after evaluation; wire it lazily.
    tasks.matching { it.name == "check" }.configureEach { dependsOn("coverageVerification") }
}
