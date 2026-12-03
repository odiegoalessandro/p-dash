plugins {
    id("pdash.android.library")
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.personaldashboard.widget"

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)
}
