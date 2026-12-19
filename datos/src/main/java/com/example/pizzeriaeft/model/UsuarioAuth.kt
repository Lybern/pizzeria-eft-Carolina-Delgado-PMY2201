package com.example.pizzeriaeft.model

/**
 * Roles autorizados dentro de PizzeriaApp · Artisan Leña.
 *
 * - [PERSONAL]: Acceso completo a gestión operativa (pedidos, clientes, catálogo,
 *   repartidores, inventario y envío de promociones).
 * - [CLIENTE]: Acceso al portal de cliente (menú gourmet, personalización de pedidos,
 *   seguimiento en vivo, historial de compras y bandeja de notificaciones/promociones).
 */
enum class RolUsuario(val etiqueta: String) {
    PERSONAL("Personal Autorizado"),
    CLIENTE("Cliente")
}

/**
 * Cuenta autenticada del sistema.
 * Almacena únicamente el [hashContrasenia] con SHA-256 + salt aleatorio (nunca texto plano)
 * y controla intentos fallidos consecutivos para prevenir accesos no autorizados.
 */
data class CuentaUsuario(
    val id: String,
    val nombre: String,
    val correo: String,
    val telefono: String,
    val hashContrasenia: String,
    val rol: RolUsuario,
    val clienteId: String? = null,
    val intentosFallidos: Int = 0,
    val bloqueadaHastaEpochMs: Long = 0L,
    val activa: Boolean = true
) {
    /** Indica si la cuenta se encuentra temporalmente bloqueada por intentos fallidos. */
    fun estaBloqueada(ahoraEpochMs: Long = System.currentTimeMillis()): Boolean =
        bloqueadaHastaEpochMs > ahoraEpochMs

    /** Segundos restantes de bloqueo temporal (0 si no está bloqueada). */
    fun segundosRestantesBloqueo(ahoraEpochMs: Long = System.currentTimeMillis()): Long =
        ((bloqueadaHastaEpochMs - ahoraEpochMs).coerceAtLeast(0L) + 999L) / 1000L
}

/**
 * Representa una solicitud temporal de recuperación de contraseña protegida por código OTP.
 */
data class SolicitudRecuperacion(
    val correo: String,
    val codigoOtp: String,
    val expiraEpochMs: Long,
    val verificada: Boolean = false
) {
    /** Indica si el código temporal ya superó su ventana de vigencia. */
    fun estaExpirada(ahoraEpochMs: Long = System.currentTimeMillis()): Boolean =
        ahoraEpochMs > expiraEpochMs
}

/**
 * Sesión autenticada activa en la aplicación.
 */
data class SesionActiva(
    val cuenta: CuentaUsuario,
    val inicioEpochMs: Long = System.currentTimeMillis()
)
