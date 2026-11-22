plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.fjnu.mobilesoft.exp3"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.fjnu.mobilesoft.exp3"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.google.material)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
}
