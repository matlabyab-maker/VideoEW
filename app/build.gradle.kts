plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.videow"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.videow"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Keep the main Kotlin source file shallow: app/src/MainActivity.kt
    sourceSets.getByName("main").java.srcDirs("src")
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("org.videolan.android:libvlc-all:3.7.8")
}
