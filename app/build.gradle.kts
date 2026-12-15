plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.iossimulator"
    compileSdk = 35
    ndkVersion = "27.2.12479018"

    defaultConfig {
        applicationId = "com.iossimulator"
        minSdk = 28
        targetSdk = 35
        versionCode = 4
        versionName = "0.4.0"
        externalNativeBuild {
            cmake { cppFlags += listOf("-std=c++20") }
        }
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        jniLibs {
            // Extract native payloads into nativeLibraryDir so the QEMU launcher can exec them.
            useLegacyPackaging = true
        }
    }

}
