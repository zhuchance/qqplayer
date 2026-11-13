plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.ttplayer.core"
    compileSdk = 34
    defaultConfig {
        minSdk = 29
    }
}

dependencies { implementation("androidx.documentfile:documentfile:1.0.1") }

