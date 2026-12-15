plugins {
    id("com.android.application")
}

android {
    namespace = "app.edge.dev"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.edge.dev"
        minSdk = 26
        targetSdk = 33
        versionCode = 15
        versionName = "3.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
