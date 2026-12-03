// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    base
    id("pdash.feature-dependencies")
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.devtools.ksp) apply false
    alias(libs.plugins.jetbrains.kotlin.plugin.serialization) apply false
    alias(libs.plugins.hilt.android) apply false
}

// Single entry point for the static-analysis gates. Detekt covers both the
// formatting rules (via detekt-formatting) and the static-analysis rules; Android
// Lint covers the platform-specific checks. Both must be green for this to pass.
val qualityCheck = tasks.register("qualityCheck") {
    group = "verification"
    description = "Runs Detekt (formatting + static analysis) and Android Lint for every module."
}

gradle.projectsEvaluated {
    val analysisTasks = subprojects.flatMap { module ->
        listOfNotNull(
            module.tasks.findByName("detekt"),
            module.tasks.findByName("lint"),
        )
    }
    qualityCheck.configure { dependsOn(analysisTasks) }
}

// Coverage gate (PROJECT_PLAN R1.09). Modules opt in by applying 'pdash.logic-module'.
// There are no logic modules yet, so the gate is dormant but never silent: it reports
// the empty set instead of passing without a trace.
val verifyCoverage = tasks.register("verifyCoverage") {
    group = "verification"
    description = "Runs the 80% line-coverage gate for every designated logic module."
}

gradle.projectsEvaluated {
    val coverageGates = subprojects.mapNotNull { module -> module.tasks.findByName("coverageVerification") }
    if (coverageGates.isEmpty()) {
        verifyCoverage.configure {
            doLast {
                logger.lifecycle(
                    "verifyCoverage: no logic modules are designated yet, so the 80% line gate " +
                        "has nothing to measure. Apply 'pdash.logic-module' to a module to activate it.",
                )
            }
        }
    } else {
        verifyCoverage.configure { dependsOn(coverageGates) }
    }
}

// Integration-test gate (PROJECT_PLAN R1.08: Room/HTTP integration tests). Modules
// opt in by registering an `integrationTest` task; until one exists the aggregate
// reports the empty set loudly instead of passing without a trace.
val integrationTest = tasks.register("integrationTest") {
    group = "verification"
    description = "Runs integration tests for every module that provides them."
}

gradle.projectsEvaluated {
    val integrationTasks = subprojects.mapNotNull { module -> module.tasks.findByName("integrationTest") }
    if (integrationTasks.isEmpty()) {
        integrationTest.configure {
            doLast {
                logger.lifecycle(
                    "integrationTest: no integration-test suites are defined yet. Module integration " +
                        "tests (Room, HTTP contracts) will register an 'integrationTest' task that this " +
                        "aggregate picks up.",
                )
            }
        }
    } else {
        integrationTest.configure { dependsOn(integrationTasks) }
    }
}
