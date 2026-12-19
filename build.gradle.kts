// Archivo Gradle raíz: declara los plugins disponibles para los submódulos (:app, :datos, :core).
// Nota AGP 9.x: el soporte de Kotlin viene integrado, por lo que no se aplica org.jetbrains.kotlin.android.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
