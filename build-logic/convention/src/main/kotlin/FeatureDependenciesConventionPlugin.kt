package dev.personaldashboard.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

private const val FEATURE_PATH_PREFIX = ":feature:"

class FeatureDependenciesConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val checkTask = target.tasks.register(
            "checkFeatureDependencies",
            CheckFeatureDependenciesTask::class.java,
        ) {
            group = "verification"
            description = "Fails when a feature module depends on another feature module."
        }

        // Dependencies are declared while each module is evaluated, so compute the
        // violations once every module's build script has run and store them as a
        // serializable task input. This keeps the task compatible with the
        // configuration cache.
        target.gradle.projectsEvaluated {
            val detectedViolations = target.rootProject.subprojects
                .filter { it.path.startsWith(FEATURE_PATH_PREFIX) }
                .flatMap { feature ->
                    feature.configurations.flatMap { configuration ->
                        configuration.dependencies
                            .withType(ProjectDependency::class.java)
                            .filter { it.path.startsWith(FEATURE_PATH_PREFIX) && it.path != feature.path }
                            .map { dependency ->
                                "${feature.path} -> ${dependency.path} (${configuration.name})"
                            }
                    }
                }
            checkTask.configure { violations.set(detectedViolations) }
        }

        target.tasks.named("check") {
            dependsOn(checkTask)
        }
    }
}
