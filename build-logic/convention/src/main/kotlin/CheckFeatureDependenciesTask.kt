package dev.personaldashboard.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction

abstract class CheckFeatureDependenciesTask : DefaultTask() {

    @get:Input
    abstract val violations: ListProperty<String>

    @TaskAction
    fun verify() {
        val offending = violations.get()
        if (offending.isNotEmpty()) {
            throw GradleException(
                "Feature modules must not depend on other feature modules:\n" +
                    offending.joinToString(separator = "\n")
            )
        }
    }
}
