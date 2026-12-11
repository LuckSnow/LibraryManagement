import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use(::load)
    }
}

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.example.librarymanagement"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.librarymanagement"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    sourceSets {
        getByName("debug") {
            // Keep one generated catalog asset while packaging it only in Debug APKs.
            assets.directories.add("src/androidTest/assets")
        }
    }

    buildTypes {
        debug {
            buildConfigField(
                "String",
                "DEMO_ADMIN_PASSWORD",
                buildConfigString(localProperties.getProperty("booknest.demoAdminPassword", ""))
            )
        }
        release {
            buildConfigField("String", "DEMO_ADMIN_PASSWORD", "\"\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
        buildFeatures {
            viewBinding = true
            buildConfig = true
        }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.swiperefreshlayout)
    implementation(libs.core.splashscreen)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.glide)
    implementation(libs.epub4j.core) {
        exclude(group = "xmlpull", module = "xmlpull")
    }
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
