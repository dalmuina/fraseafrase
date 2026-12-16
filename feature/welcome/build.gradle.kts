plugins {
    id("fraseafrase.android.feature")
}

android {
    namespace = "com.dalmuina.fraseafrase.feature.welcome"
}

dependencies {
    // BackHandler of the welcome and "How it works" (design D4 of add-welcome-tutorial).
    implementation(libs.androidx.activity.compose)

    // Espresso 3.7.0 instead of the 3.5.0 from the Compose BOM, which fails on Android 17 (same fix as
    // :feature:settings).
    androidTestImplementation(libs.androidx.test.espresso.core)
}

// Project dependencies (:core:domain, :core:designsystem) are added by the convention plugin.
// A feature does not depend on other features nor on :core:data.
