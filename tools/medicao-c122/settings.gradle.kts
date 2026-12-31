// Projeto independente: não faz parte do settings.gradle.kts do MeuPonto.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        // Mesmo catálogo do MeuPonto: as medições só valem com as mesmas versões de Room e WorkManager.
        create("libs") { from(files("../../gradle/libs.versions.toml")) }
    }
}

rootProject.name = "medicao-c122"
include(":app")
