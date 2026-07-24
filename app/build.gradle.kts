import groovy.json.JsonSlurper
import java.util.Properties

// secretsPropertiesPriorityFixed
// Prioridade de propriedades locais:
// 1) secrets.properties          -> chaves reais locais, não versionadas
// 2) local.properties            -> fallback local do desenvolvedor
// 3) local.defaults.properties   -> placeholders seguros do repositório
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

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val secrets = Properties().apply {
    val secretsFile = rootProject.file("secrets.properties")
    if (secretsFile.exists()) {
        secretsFile.inputStream().use { load(it) }
    }
}

fun secrets(key: String, fallback: String = "") = secrets.getProperty(key, fallback)

/*
 * Link usado por todos os botões que direcionam para a Play Store.
 *
 * Pode ser sobrescrito em gradle.properties:
 * MEU_PONTO_PLAY_STORE_URL=https://play.google.com/store/apps/details?id=br.com.tlmacedo.meuponto
 *
 * Também pode ser informado com:
 * -PMEU_PONTO_PLAY_STORE_URL="https://..."
 */
val playStoreUrl = providers.gradleProperty("MEU_PONTO_PLAY_STORE_URL")
    .orElse(
        "https://play.google.com/apps/internaltest/4701377844863163760"
    )
    .get()

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "br.com.tlmacedo.meuponto"
    compileSdk = 36

    defaultConfig {
        manifestPlaceholders["ADMOB_APP_ID"] = secrets("ADMOB_APP_ID")
        buildConfigField("String", "ADMOB_BANNER_ID", "\"${secrets("ADMOB_BANNER_ID")}\"")
        buildConfigField(
            "String", "ADMOB_INTERSTITIAL_ID", "\"${secrets("ADMOB_INTERSTITIAL_ID_RELEASE")}\""
        )
        buildConfigField(
            "String",
            "ADMOB_OPEN_APP_ID",
            "\"${secrets("ADMOB_OPEN_APP_ID_RELEASE")}\""
        )
        buildConfigField("String", "DROPBOX_APP_KEY", "\"${secrets("DROPBOX_APP_KEY")}\"")
        buildConfigField("String", "ONEDRIVE_CLIENT_ID", "\"${secrets("ONEDRIVE_CLIENT_ID")}\"")
        buildConfigField("Boolean", "PROPAGANDA_HABILITADA", "false")
        buildConfigField("Boolean", "ASSINATURA_TEST_OVERRIDE_ENABLED", "false")
        /*
         * URL pública do manifest de splashes remotas.
         * Exemplo em secrets.properties:
         * SPLASH_MANIFEST_URL=https://meuponto-splash.pages.dev/manifest.json
         *
         * Se vazio, a splash remota fica desativada e o app usa apenas a splash local.
         */
        buildConfigField(
            "String",
            "SPLASH_MANIFEST_URL",
            secrets("SPLASH_MANIFEST_URL").asBuildConfigString()
        )
        buildConfigField(
            "String",
            "PLAY_STORE_URL",
            playStoreUrl.asBuildConfigString()
        )

        applicationId = "br.com.tlmacedo.meuponto"
        minSdk = 26
        targetSdk = 36
        version = "1.2"
        versionCode = 28
        versionName = "1.2.28"

        testInstrumentationRunner = "br.com.tlmacedo.meuponto.HiltTestRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    sourceSets {
        getByName("androidTest") {
            assets.srcDirs(files("$projectDir/schemas"))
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
            manifestPlaceholders["appIcon"] = "@drawable/icone_meu_ponto_debug"
            manifestPlaceholders["appRoundIcon"] = "@drawable/icone_meu_ponto_debug"
            // A tela de Local de Trabalho usa ${MAPS_API_KEY} no Manifest.
            // No debug, ela deve resolver para a chave liberada para
            // br.com.tlmacedo.meuponto.debug + SHA do debug keystore.
            manifestPlaceholders["MAPS_API_KEY"] = secrets("MAPS_API_KEY_DEBUG")
            applicationIdSuffix = ".debug"
            isDebuggable = true
            buildConfigField("Boolean", "PROPAGANDA_HABILITADA", "false")
            buildConfigField("Boolean", "ASSINATURA_TEST_OVERRIDE_ENABLED", "true")
            buildConfigField(
                "String",
                "CHAMADO_API_BASE_URL",
                "\"${secrets("CHAMADO_API_BASE_URL_DEBUG") ?: ""}\""
            )

        }

        release {
            manifestPlaceholders["appIcon"] = "@drawable/icone_meu_ponto"
            manifestPlaceholders["appRoundIcon"] = "@drawable/icone_meu_ponto"
            // A tela de Local de Trabalho usa ${MAPS_API_KEY} no Manifest.
            // No release, ela deve resolver para a chave liberada para
            // br.com.tlmacedo.meuponto + assinatura de produção.
            manifestPlaceholders["MAPS_API_KEY"] = secrets("MAPS_API_KEY_RELEASE")
            manifestPlaceholders["ADMOB_APP_ID"] = secrets("ADMOB_APP_ID")
            buildConfigField(
                "String",
                "CHAMADO_API_BASE_URL",
                "\"${secrets("CHAMADO_API_BASE_URL_RELEASE") ?: ""}\""
            )
            buildConfigField(
                "String", "ADMOB_BANNER_ID", "\"${secrets("ADMOB_BANNER_ID")}\""
            )
            buildConfigField(
                "String", "ADMOB_INTERSTITIAL_ID", "\"${secrets("ADMOB_INTERSTITIAL_ID_RELEASE")}\""
            )
            buildConfigField(
                "String",
                "ADMOB_OPEN_APP_ID",
                "\"${secrets("ADMOB_OPEN_APP_ID_RELEASE")}\""
            )
            buildConfigField("String", "DROPBOX_APP_KEY", "\"${secrets("DROPBOX_APP_KEY")}\"")
            buildConfigField("String", "ONEDRIVE_CLIENT_ID", "\"${secrets("ONEDRIVE_CLIENT_ID")}\"")
            buildConfigField("Boolean", "ASSINATURA_TEST_OVERRIDE_ENABLED", "false")

            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "FULL"
            }
        }

        /**
         * Build type para testes de release que permite o uso de ferramentas de debug
         * como o script de backup/restore.
         */
        create("releaseDebug") {
            initWith(getByName("release"))
            // Mantém a mesma chave do release, pois este build type usa
            // assinatura/package de release para testes assistidos.
            manifestPlaceholders["MAPS_API_KEY"] = secrets("MAPS_API_KEY_RELEASE")
            isDebuggable = true
            buildConfigField(
                "String",
                "CHAMADO_API_BASE_URL",
                "\"${secrets("CHAMADO_API_BASE_URL_RELEASE") ?: ""}\""
            )
            buildConfigField("Boolean", "ASSINATURA_TEST_OVERRIDE_ENABLED", "true")
            signingConfig = signingConfigs.getByName("release")
            matchingFallbacks += listOf("release")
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
            freeCompilerArgs.addAll(
                "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
                "-opt-in=androidx.compose.animation.ExperimentalSharedTransitionApi"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE*"
            excludes += "META-INF/NOTICE*"
            excludes += "META-INF/ASL2.0"
            excludes += "META-INF/*.kotlin_module"
            excludes += "**/LICENSE-notice.md"

            pickFirsts += "META-INF/LICENSE-notice.md"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

tasks.register("checkGoogleDriveOAuthConfig") {
    group = "verification"
    description = "Valida se o google-services.json local tem OAuth Android para Google Drive."

    doLast {
        val googleServicesFile = file("google-services.json")
        if (!googleServicesFile.exists()) {
            throw GradleException(
                "Arquivo app/google-services.json não encontrado. Baixe o arquivo atualizado do Firebase Console."
            )
        }

        val root = JsonSlurper().parse(googleServicesFile) as? Map<*, *>
            ?: throw GradleException("app/google-services.json inválido: raiz JSON não é um objeto.")
        val projectInfo = root["project_info"] as? Map<*, *>
            ?: throw GradleException("app/google-services.json inválido: project_info ausente.")
        val clients = root["client"] as? List<*>
            ?: throw GradleException("app/google-services.json inválido: client ausente.")

        val projectNumber = projectInfo["project_number"]?.toString()
        val projectId = projectInfo["project_id"]?.toString()
        val expectedProjectNumber = "330325447853"
        val expectedProjectId = "meuponto-54c95"

        if (projectNumber != expectedProjectNumber || projectId != expectedProjectId) {
            throw GradleException(
                "app/google-services.json aponta para project_id=$projectId/project_number=$projectNumber. " +
                        "Esperado: $expectedProjectId/$expectedProjectNumber."
            )
        }

        fun clientForPackage(packageName: String): Map<*, *>? =
            clients
                .mapNotNull { it as? Map<*, *> }
                .firstOrNull { client ->
                    val clientInfo = client["client_info"] as? Map<*, *>
                    val androidInfo = clientInfo?.get("android_client_info") as? Map<*, *>
                    androidInfo?.get("package_name") == packageName
                }

        fun hasAndroidOAuthClient(client: Map<*, *>): Boolean {
            val oauthClients = client["oauth_client"] as? List<*> ?: return false
            return oauthClients
                .mapNotNull { it as? Map<*, *> }
                .any { it["client_type"]?.toString() == "1" && !it["client_id"].isNullOrBlankString() }
        }

        val expectedPackages = listOf(
            "br.com.tlmacedo.meuponto",
            "br.com.tlmacedo.meuponto.debug"
        )

        val missingPackages = expectedPackages.filter { clientForPackage(it) == null }
        if (missingPackages.isNotEmpty()) {
            throw GradleException(
                "app/google-services.json não contém os packages Android: ${missingPackages.joinToString()}. " +
                        "Cadastre-os no Firebase/Google Cloud e baixe o JSON novamente."
            )
        }

        val packagesWithoutOauth = expectedPackages.filter { packageName ->
            val client = clientForPackage(packageName) ?: return@filter true
            !hasAndroidOAuthClient(client)
        }
        if (packagesWithoutOauth.isNotEmpty()) {
            throw GradleException(
                "app/google-services.json está sem oauth_client Android para: ${packagesWithoutOauth.joinToString()}. " +
                        "Cadastre SHA-1/SHA-256 no Firebase/Google Cloud, baixe o JSON atualizado e substitua app/google-services.json."
            )
        }

        println("Google Drive OAuth OK: project=$projectId packages=${expectedPackages.joinToString()}")
    }
}

fun Any?.isNullOrBlankString(): Boolean = this?.toString()?.isBlank() ?: true

dependencies {
    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.billing.ktx)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.remoteconfig)

    // AdMob
    implementation(libs.play.services.ads)

    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.exifinterface)

    // Startup
    implementation(libs.androidx.startup.runtime)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.windowSizeClass)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.reorderable)

    // Hilt
    implementation(libs.hilt.android)
    implementation(libs.play.services.ads.api)
    implementation(libs.vision.common)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.kotlinx.serialization.json)
    ksp(libs.room.compiler)
    testImplementation(libs.room.testing)
    androidTestImplementation(libs.room.testing)

    // Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    // DataStore
    implementation(libs.datastore.preferences)
    implementation(libs.androidx.security.crypto)
    implementation(libs.play.review)
    implementation(libs.play.app.update)
    implementation(libs.androidx.splashscreen)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.common)

    // Timber
    implementation(libs.timber)

    // Biometrics
    implementation(libs.androidx.biometric.ktx)

    // Networking
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)

    // Coil
    implementation(libs.coil.compose)

    // Accompanist
    implementation(libs.accompanist.permissions)

    // Location & Maps
    implementation(libs.play.services.location)
    implementation(libs.play.services.maps)
    implementation(libs.maps.compose)

    // MLKit
    implementation(libs.play.services.mlkit.text.recognition)
    implementation(libs.play.services.mlkit.document.scanner)

    // CameraX
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.extensions)

    // Browser (Custom Tabs para OAuth Dropbox/OneDrive)
    implementation(libs.androidx.browser)

    // Google Drive API
    implementation(libs.play.services.auth)
    implementation(libs.google.api.client.android) {
        exclude(group = "org.apache.httpcomponents")
    }
    implementation(libs.google.api.services.drive)

    // Jetpack Glance (Widgets)
    implementation(libs.androidx.glance)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    // Wear OS DataLayer
    implementation("com.google.android.gms:play-services-wearable:19.0.0")

    // Testes
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // Testes adicionais
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.arch.core.testing)
    testImplementation(libs.truth)

    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.android.compiler)
    androidTestImplementation(libs.mockk.android)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.truth)
}
