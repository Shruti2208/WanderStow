plugins {
    id("com.android.test")
}

android {
    namespace = "com.shruti.wanderstow.baselineprofile"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 34
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"
    // Keep the test runner in its own process so it can cold-start the target app.
    experimentalProperties["android.experimental.self-instrumenting"] = true
    buildTypes.create("profileGeneration") {
        initWith(buildTypes.getByName("debug"))
    }
}

androidComponents {
    beforeVariants(selector().withBuildType("debug")) { variant ->
        variant.enable = false
    }
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.junit)
}
