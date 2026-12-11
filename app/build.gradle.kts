import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    // Firebase: lee app/google-services.json
    alias(libs.plugins.google.services)
}

// Datos de la llave de firma: viven en keystore.properties (fuera de git), nunca en este archivo.
val keystoreProperties = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "com.example.equipo5cuidados"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.equipo5cuidados"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val localProperties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            localProperties.load(localPropertiesFile.inputStream())
        }
        val geminiApiKey = localProperties.getProperty("GEMINI_API_KEY", "")
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
        val sqliteCloudUrl = localProperties.getProperty("SQLITECLOUD_URL", "https://sin-configurar.invalid/")
        val sqliteCloudApiKey = localProperties.getProperty("SQLITECLOUD_API_KEY", "")
        buildConfigField("String", "SQLITECLOUD_URL", "\"$sqliteCloudUrl\"")
        buildConfigField("String", "SQLITECLOUD_API_KEY", "\"$sqliteCloudApiKey\"")
    }

    signingConfigs {
        create("release") {
            // En la computadora de un compañero sin la llave, no se firma (pero compila igual).
            if (keystoreProperties.isNotEmpty()) {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 completo: reduce, optimiza y ofusca todo el código. Sin packageScope: optimizar
            // solo algunos paquetes rompía la app (IllegalAccessError en kotlin.sequences).
            // Las reglas de R8 están en src/main/keepRules/rules.keep.
            optimization {
                enable = true
            }
            if (keystoreProperties.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Red: Retrofit + Gson + registro de peticiones
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.coroutines.android)

    // Base de datos local: Room (el compilador corre con KSP)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Preferencias pequeñas (clave-valor)
    implementation(libs.androidx.datastore.preferences)

    // Firebase Authentication (el BoM fija versiones compatibles entre sí)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // .await() sobre las Task de Firebase dentro de corrutinas
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
