plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "br.com.tlmacedo.medicaoc122"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.tlmacedo.medicaoc122"
        // P18: cópias do app com processo próprio (-Psufixo=ctl, c4...), para medir casos lado a lado sem um acordar o outro.
        providers.gradleProperty("sufixo").orNull?.let { applicationIdSuffix = ".$it" }
        // Iguais aos do MeuPonto: o reinício (M5) depende do targetSdk.
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    // P18 revista: -Pcopias=9 gera p1 a p9 numa chamada só do Gradle, todas com o mesmo código.
    providers.gradleProperty("copias").orNull?.toInt()?.let { total ->
        flavorDimensions += "copia"
        productFlavors { for (i in 1..total) create("p$i") { applicationIdSuffix = ".p$i" } }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21 }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.androidx.work.runtime.ktx)
    // P18 revista: a versão que o build do MeuPonto resolve (o catálogo declara outra, mais antiga).
    implementation(libs.androidx.lifecycle.process) { version { strictly("2.9.4") } }
    implementation(libs.kotlinx.coroutines.android)

    // Hilt: para provar o que acontece quando Application.super.onCreate() não é chamado.
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Extra (b): abrir e migrar por caminho absoluto.
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Só pelos ContentProviders que registram no manifesto (M6). Sem google-services.json e sem chaves reais.
    implementation(platform(libs.firebase.bom))
    implementation("com.google.firebase:firebase-common")
    implementation(libs.play.services.ads)
    implementation(libs.vision.common)
}
