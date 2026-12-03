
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
            // Personal sideloaded app: sign release with the debug keystore so it installs over
            // the debug build (same signature) without uninstalling and losing the placed widget.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
}
