plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "br.com.contas"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.contas"
        minSdk = 26
        targetSdk = 35
        // O CI sobrescreve com -PversionCode=<build> e -PversionName=<versao>.
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 5
        versionName = (project.findProperty("versionName") as String?) ?: "1.2.2"
    }

    // Assinatura: a keystore vem dos secrets do GitHub Actions (KEYSTORE_BASE64 etc.),
    // decodificada no runner e apontada por KEYSTORE_PATH. Sem ela, o build local usa a chave debug.
    // Usar SEMPRE a mesma chave e o que permite atualizar o app sem desinstalar.
    val ksEnv = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
    val temAssinatura = ksEnv != null && file(ksEnv).exists()
    signingConfigs {
        if (temAssinatura) {
            create("release") {
                storeFile = file(ksEnv!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (temAssinatura) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // debug tambem assinado com a chave fixa, para poder atualizar sem desinstalar
            if (temAssinatura) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.navigation:navigation-compose:2.8.2")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
