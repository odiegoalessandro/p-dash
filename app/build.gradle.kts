plugins {
    id("pdash.android.application")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "dev.personaldashboard"

    defaultConfig {
        applicationId = "dev.personaldashboard"
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing material comes only from the trusted tag workflow, through
    // environment variables. Locally and in pull requests they are absent, so the
    // release build stays unsigned and no secret is ever required or committed.
    val releaseKeystorePath = System.getenv("PDASH_RELEASE_KEYSTORE")
    signingConfigs {
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = System.getenv("PDASH_RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PDASH_RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("PDASH_RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:authentication"))
    implementation(project(":core:calendar"))
    implementation(project(":core:common"))
    implementation(project(":core:database"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:news"))
    implementation(project(":core:notifications"))
    implementation(project(":core:synchronization"))
    implementation(project(":core:tasks"))
    implementation(project(":core:weather"))
    implementation(project(":core:youtube"))
    implementation(project(":feature:calendar"))
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:news"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:tasks"))
    implementation(project(":feature:weather"))
    implementation(project(":feature:youtube"))
    implementation(project(":widget"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    // The app observes the outbox directly to trigger sync drains; :core:database
    // keeps Room as an implementation detail, so the composition root declares it.
    implementation(libs.androidx.room.runtime)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.core)
}
