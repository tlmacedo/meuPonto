import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

/*
 * CHM-20260822-D8EEE0D0: mesma chave de assinatura do app do celular (ver
 * app/build.gradle.kts) — a Play Store exige que o app do relógio e o do
 * celular, publicados sob o mesmo app, sejam assinados com a mesma chave.
 * Cada build.gradle.kts é um script isolado, então esse helper precisa
 * existir aqui também (não dá pra reaproveitar a função do módulo :app).
 */
val localSecretProperties = Properties().apply {
    listOf(
        rootProject.file("local.defaults.properties"),
        rootProject.file("local.properties"),
        rootProject.file("secrets.properties"),
    ).forEach { file ->
        if (file.exists()) {
            file.inputStream().use(::load)
        }
    }
}

fun secrets(key: String): String =
    localSecretProperties.getProperty(key)
        ?: System.getenv(key)
        ?: "DEFAULT_${key}"

android {
    namespace = "br.com.tlmacedo.meuponto.wear"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.tlmacedo.meuponto"
        minSdk = 30
        targetSdk = 35
        version = "1.0"
        versionCode = 39
        versionName = "1.0.39"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            val releaseStoreFile = secrets("RELEASE_STORE_FILE")
            val releaseStorePassword = secrets("RELEASE_STORE_PASSWORD")
            val releaseKeyAlias = secrets("RELEASE_KEY_ALIAS")
            val releaseKeyPassword = secrets("RELEASE_KEY_PASSWORD")

            if (!releaseStoreFile.isNullOrBlank() && !releaseStorePassword.isNullOrBlank() && !releaseKeyAlias.isNullOrBlank() && !releaseKeyPassword.isNullOrBlank()) {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            /*
             * Mesmo sufixo do app/build.gradle.kts: o Data Layer do Wear OS
             * exige applicationId E assinatura iguais entre o app do
             * celular e o do relógio para trocar mensagens (o sistema
             * bloqueia com "Mismatched certificate" se não bater). Sem
             * este sufixo, o relógio debug (assinado com a chave debug)
             * nunca conseguiria falar com o celular debug
             * (br.com.tlmacedo.meuponto.debug) nem com o de produção
             * (assinado pela Play Store) — ficaria sem par possível para
             * testar localmente.
             */
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin {
        jvmToolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
            vendor.set(JvmVendorSpec.ORACLE)
        }
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21
        }
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Faz o Roborazzi gravar as capturas (PlayStoreCapturasTest) em vez de ignorá-las.
                it.systemProperty("roborazzi.test.record", "true")
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/license.txt"
            excludes += "META-INF/NOTICE.md"
            excludes += "META-INF/NOTICE.txt"
            excludes += "META-INF/notice.txt"
            excludes += "META-INF/ASL2.0"
            excludes += "META-INF/*.kotlin_module"
        }
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation("androidx.wear.compose:compose-material:1.4.0")
    implementation("androidx.wear.compose:compose-foundation:1.4.0")
    implementation("androidx.wear.compose:compose-navigation:1.4.0")
    implementation("androidx.wear:wear-tooling-preview:1.0.0")
    implementation("androidx.wear.tiles:tiles:1.4.0")
    implementation("androidx.wear.tiles:tiles-material:1.4.0")
    implementation("androidx.wear.protolayout:protolayout:1.2.0")
    implementation("androidx.wear.protolayout:protolayout-material:1.2.0")
    implementation("androidx.wear.protolayout:protolayout-expression:1.2.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.0")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Testes
    testImplementation(libs.junit)
    // Capturas de tela do relógio para a ficha do Play Console (ver PlayStoreCapturasTest).
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
