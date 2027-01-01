import com.dalmuina.fraseafrase.buildlogic.requireCoverage

plugins {
    id("fraseafrase.android.library")
    id("fraseafrase.hilt")
    id("fraseafrase.persistence")
}

android {
    namespace = "com.dalmuina.fraseafrase.core.data"
}

// ADR-0010: data sources y repositorios que implementan los puertos de :core:domain.
// Room 3, DataStore, SQLite empaquetado y serialización se aplican en fraseafrase.persistence (ADR-0013).
dependencies {
    implementation(projects.core.domain)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.billing.ktx)

    testImplementation(projects.core.testing)

    // ADR-0030: tests de migración de practice.db en dispositivo.
    androidTestImplementation(libs.room3.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}

// ADR-0013: 80 % de líneas en la capa de datos. El código generado por Room se excluye en Quality.kt.
requireCoverage(ruleName = "Datos", minPercent = 80)
