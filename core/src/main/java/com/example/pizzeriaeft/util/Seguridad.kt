package com.example.pizzeriaeft.util

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Niveles de fortaleza evaluados en tiempo real al crear o restablecer una contraseña.
 */
enum class NivelSeguridadContrasenia(val etiqueta: String, val nivelBarras: Int) {
    VACIA("Sin ingresar", 0),
    DEBIL("Débil", 1),
    MEDIA("Aceptable", 2),
    ALTA("Fuerte", 3),
    OPTIMA("Óptima", 4)
}

/**
 * Utilidad criptográfica pura para el módulo de autenticación y recuperación de contraseñas.
 *
 * - Nunca almacena contraseñas en texto plano: aplica hash **SHA-256 con salt aleatorio
 *   de 16 bytes** por cada credencial (`"$saltHex:$digestHex"`).
 * - Usa comparación en tiempo constante (`MessageDigest.isEqual`) para mitigar ataques de tiempo.
 * - Genera códigos OTP temporales de 6 dígitos con `SecureRandom` para restablecer contraseñas.
 */
object Seguridad {
    private const val ALGORITMO = "SHA-256"
    private const val TAMANO_SALT_BYTES = 16
    private const val SEPARADOR = ":"
    private val randomSeguro = SecureRandom()

    /**
     * Genera un hash salted SHA-256 irrepetible para la [contraseniaPlana] recibida.
     * Retorna cadena vacía si la entrada está en blanco.
     */
    fun hashContrasenia(contraseniaPlana: String): String {
        val limpia = contraseniaPlana.trim()
        if (limpia.isEmpty()) return ""

        val salt = ByteArray(TAMANO_SALT_BYTES)
        randomSeguro.nextBytes(salt)
        val saltHex = salt.toHex()
        val digestHex = calcularSha256(saltHex + limpia)
        return "$saltHex$SEPARADOR$digestHex"
    }

    /**
     * Verifica si [contraseniaPlana] coincide con un [hashAlmacenado] en formato `salt:digest`.
     */
    fun verificarContrasenia(contraseniaPlana: String, hashAlmacenado: String): Boolean {
        val limpia = contraseniaPlana.trim()
        if (limpia.isEmpty() || hashAlmacenado.isBlank()) return false

        val partes = hashAlmacenado.split(SEPARADOR)
        if (partes.size != 2) return false

        val (saltHex, hashEsperado) = partes
        val hashCalculado = calcularSha256(saltHex + limpia)
        return MessageDigest.isEqual(
            hashCalculado.toByteArray(Charsets.UTF_8),
            hashEsperado.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Genera un código numérico aleatorio seguro de 6 dígitos (ej. `"482915"`)
     * para confirmar identidad en el flujo de recuperación de contraseña.
     */
    fun generarCodigoRecuperacion(): String {
        val numero = randomSeguro.nextInt(1_000_000)
        return "%06d".format(numero)
    }

    /**
     * Evalúa la fortaleza visual de la contraseña según longitud y diversidad de caracteres.
     */
    fun evaluarFortaleza(contrasenia: String): NivelSeguridadContrasenia {
        val limpia = contrasenia.trim()
        if (limpia.isEmpty()) return NivelSeguridadContrasenia.VACIA

        var puntaje = 0
        if (limpia.length >= 6) puntaje++
        if (limpia.any { it.isDigit() } && limpia.any { it.isLetter() }) puntaje++
        if (limpia.any { it.isUpperCase() } && limpia.any { it.isLowerCase() }) puntaje++
        if (limpia.length >= 10 || limpia.any { !it.isLetterOrDigit() }) puntaje++

        return when (puntaje) {
            0, 1 -> NivelSeguridadContrasenia.DEBIL
            2 -> NivelSeguridadContrasenia.MEDIA
            3 -> NivelSeguridadContrasenia.ALTA
            else -> NivelSeguridadContrasenia.OPTIMA
        }
    }

    /**
     * Enmascara parcialmente un correo electrónico (ej. `ca***@pizzeria.cl`)
     * para mostrar confirmación de envío sin exponer el dato completo.
     */
    fun enmascararCorreo(correo: String): String {
        val limpio = correo.trim()
        val arroba = limpio.indexOf('@')
        if (arroba <= 1) return limpio
        val visible = limpio.take(2)
        val dominio = limpio.substring(arroba)
        return "$visible***$dominio"
    }

    private fun calcularSha256(entrada: String): String {
        val digest = MessageDigest.getInstance(ALGORITMO)
            .digest(entrada.toByteArray(Charsets.UTF_8))
        return digest.toHex()
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { byte -> "%02x".format(byte) }
}
