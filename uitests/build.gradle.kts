plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.kotlin.android)
}

/*
 * Testes de interface "caixa-preta" (UI Automator) contra o APK debug do app.
 * Ficam num módulo próprio para não depender do androidTest do :app.
 * Rodar: ./gradlew :uitests:connectedDebugAndroidTest   (ou tools/ui_tests.sh)
 */
android {
    namespace = "br.com.tlmacedo.meuponto.uitests"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlinOptions { jvmTarget = "21" }

    targetProjectPath = ":app"
    // O teste roda no próprio processo (não no do app): precisa poder encerrar e reabrir o app.
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.junit)
    implementation("androidx.test:runner:1.6.2")
    implementation(libs.androidx.uiautomator)
    implementation(libs.truth)
}
