
plugins {
    id("com.android.application")
}

android {
    namespace = "com.lgaleano.berlinglow"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lgaleano.berlinglow"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
}
