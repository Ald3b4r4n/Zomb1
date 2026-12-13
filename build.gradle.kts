plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Versão única do projeto. Sobrescreva com -Pzomb1.version=1.2.3
val zomb1Version: String = providers.gradleProperty("zomb1.version").orElse("1.0.0").get()
allprojects {
    extra["zomb1Version"] = zomb1Version
}
