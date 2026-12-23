plugins {
    id("com.android.library")
    id("kotlin-android")
}

android {
    namespace = "bravobit.nl.ffmpegandroid"
    //ndkVersion "22.0.7026061"
    compileSdk = Versions.compileSdkVersion
    buildToolsVersion = "34.0.0"

    defaultConfig {
        consumerProguardFile("proguard-rules.pro")

        minSdk = Versions.minSdkVersion
        targetSdk = Versions.targetSdkVersion

        /*ndk {
            abiFilters.addAll(setOf("x86", "x86_64", "armeabi-v7a", "arm64-v8a"))
        }*/
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packagingOptions {
        resources {
            excludes.apply {
                add("META-INF/*")
            }
            jniLibs.pickFirsts.apply {
                add("**/*.so")
            }
        }
    }
}

dependencies { /**/ }

