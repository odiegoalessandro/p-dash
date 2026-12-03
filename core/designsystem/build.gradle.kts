plugins {
    id("pdash.android.library")
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.personaldashboard.core.designsystem"

    buildFeatures {
        compose = true
    }
}

dependencies {
    api(project(":core:common"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
