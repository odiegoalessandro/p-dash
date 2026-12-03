plugins {
    `kotlin-dsl`
}

group = "dev.personaldashboard.buildlogic"

dependencies {
    implementation(libs.android.gradlePlugin)
    implementation(libs.detekt.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "pdash.android.application"
            implementationClass = "dev.personaldashboard.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "pdash.android.library"
            implementationClass = "dev.personaldashboard.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("featureDependencies") {
            id = "pdash.feature-dependencies"
            implementationClass = "dev.personaldashboard.buildlogic.FeatureDependenciesConventionPlugin"
        }
        register("logicModule") {
            id = "pdash.logic-module"
            implementationClass = "dev.personaldashboard.buildlogic.LogicModuleConventionPlugin"
        }
    }
}
