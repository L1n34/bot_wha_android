plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Chiave di firma: arriva dai segreti della repository tramite variabili d'ambiente.
// Se non c'e', la build usa la chiave di debug e l'APK resta comunque installabile.
val chiaveFile: String? = System.getenv("CHIAVE_FILE")
val chiavePassword: String? = System.getenv("CHIAVE_PASSWORD")
val chiaveAlias: String = System.getenv("CHIAVE_ALIAS") ?: "whabot"

android {
    namespace = "it.l1n34.whabot"
    compileSdk = 35

    defaultConfig {
        applicationId = "it.l1n34.whabot"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "2.0.0-beta.1"
    }

    signingConfigs {
        if (chiaveFile != null && chiavePassword != null) {
            create("rilascio") {
                storeFile = file(chiaveFile)
                storePassword = chiavePassword
                keyAlias = chiaveAlias
                keyPassword = chiavePassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("rilascio") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    flavorDimensions += "modalita"
    productFlavors {
        create("base") {
            dimension = "modalita"
            // senza servizio di accessibilita': si installa senza litigare con Play Protect
            buildConfigField("boolean", "AUTOMATICO", "false")
        }
        create("completo") {
            dimension = "modalita"
            buildConfigField("boolean", "AUTOMATICO", "true")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
}
