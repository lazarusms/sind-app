plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "br.com.sind"
    // Compose BOM 2026.12 exige compilar contra a API 37.1+ (versão menor do Android 17).
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "br.com.sind"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    // Feature 002: o app fala com o backend do Sind (POST /perguntas).
    // `./gradlew :app:installDebug -Psind.fake=true` volta ao FakeSindRepository.
    val usarFake = (project.findProperty("sind.fake") as String?)?.toBoolean() ?: false

    buildTypes {
        debug {
            // 10.0.2.2 = o computador que roda o emulador.
            buildConfigField("String", "SIND_API_URL", "\"http://10.0.2.2:8000\"")
            buildConfigField("boolean", "USAR_BACKEND", (!usarFake).toString())
        }
        release {
            // Sem servidor publicado nesta versão: release usa os dados fictícios.
            buildConfigField("String", "SIND_API_URL", "\"\"")
            buildConfigField("boolean", "USAR_BACKEND", "false")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
