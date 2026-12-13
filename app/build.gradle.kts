import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("app.cash.paparazzi")
}

// Kunci tanda tangan APK disimpan di luar kode (keystore.properties).
// Simpan file keystore baik-baik: update app harus ditandatangani kunci yang sama.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "id.modeanak"
    // Pratinjau Paparazzi butuh platform 34: ./gradlew recordPaparazziDebug -Pmodeanak.compileSdk=34
    compileSdk = (findProperty("modeanak.compileSdk") as String?)?.toInt() ?: 36

    defaultConfig {
        applicationId = "id.modeanak"
        minSdk = 28
        targetSdk = 35
        versionCode = 4
        versionName = "0.4.0"
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (keystoreProps.isNotEmpty()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    lint {
        abortOnError = true
        checkReleaseBuilds = false
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

// Pratinjau Paparazzi hanya jalan dengan -Pmodeanak.compileSdk=34 (lihat README).
tasks.withType<Test>().configureEach {
    if (findProperty("modeanak.compileSdk") == null) exclude("**/*PreviewTest*")
}
