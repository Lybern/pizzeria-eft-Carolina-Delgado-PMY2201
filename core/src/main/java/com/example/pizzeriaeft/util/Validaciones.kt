package com.example.pizzeriaeft.util

/**
 * Utilidades puras de validación con Expresiones Regulares (Regex) y Rangos (Ranges).
 *
 * Cada función `validar*` devuelve `null` cuando el dato es válido o un mensaje descriptivo
 * listo para mostrarse como `supportingText` en `OutlinedTextField` (retroalimentación en
 * tiempo real) o lanzarse dentro de `PizzeriaException.ValidacionException`.
 */
object Validaciones {
    private val REGEX_CORREO = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val REGEX_NO_DIGITO = Regex("\\D")
    private val REGEX_TELEFONO_12 = Regex("(\\d{2})(\\d{3})(\\d{3})(\\d{4})")
    private val REGEX_OTP = Regex("^\\d{6}$")

    /** Rango permitido para cantidades de productos o reposición de inventario. */
    val RANGO_CANTIDAD: IntRange = 1..100

    /** Rango permitido para precios unitarios de pizzas y combos en CLP. */
    val RANGO_PRECIO_CLP: IntRange = 1_000..500_000

    /** Rango permitido de distancia en kilómetros para repartidores locales. */
    val RANGO_DISTANCIA_KM: ClosedFloatingPointRange<Double> = 0.1..30.0

    const val CODIGO_PAIS_DEFECTO = "56"
    const val MAX_OBSERVACIONES = 200

    /** Verifica con Regex si [correo] cumple el formato estándar `nombre@dominio.ext`. */
    fun esCorreoValido(correo: String): Boolean =
        REGEX_CORREO.matches(correo.trim())

    /** Verifica si [telefono] contiene entre 8 y 12 dígitos numéricos. */
    fun esTelefonoValido(telefono: String): Boolean {
        val digitos = telefono.replace(REGEX_NO_DIGITO, "")
        return digitos.length in 8..12
    }

    /**
     * Normaliza un número telefónico a formato uniforme internacional `+XX (XXX) XXX-XXXX`
     * o `+56 (9) XXXX-XXXX` usando Regex y desestructuración de grupos de captura.
     * Retorna `null` si la cantidad de dígitos está fuera de rango.
     */
    fun formatearTelefono(entrada: String): String? {
        val digitos = entrada.replace(REGEX_NO_DIGITO, "")
        return when (digitos.length) {
            8 -> "+$CODIGO_PAIS_DEFECTO (9) ${digitos.substring(0, 4)}-${digitos.substring(4)}"
            9 -> {
                val normalizado = if (digitos.startsWith("9")) digitos else "9" + digitos.takeLast(8)
                "+$CODIGO_PAIS_DEFECTO (${normalizado.take(1)}) ${normalizado.substring(1, 5)}-${normalizado.substring(5)}"
            }
            11 -> {
                val pais = digitos.substring(0, 2)
                val area = digitos.substring(2, 5)
                val bloque1 = digitos.substring(5, 8)
                val bloque2 = digitos.substring(8, 11)
                "+$pais ($area) $bloque1-$bloque2"
            }
            12 -> {
                val coincidencia = REGEX_TELEFONO_12.matchEntire(digitos) ?: return null
                val (pais, area, bloque1, bloque2) = coincidencia.destructured
                "+$pais ($area) $bloque1-$bloque2"
            }
            else -> null
        }
    }

    /** Verifica si [cantidad] se encuentra dentro del rango permitido [RANGO_CANTIDAD]. */
    fun esCantidadValida(cantidad: Int): Boolean = cantidad in RANGO_CANTIDAD

    /** Valida nombres de personas, pizzas o entidades (mínimo 3 caracteres, no solo dígitos). */
    fun validarNombre(nombre: String, etiqueta: String = "El nombre"): String? {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) return "$etiqueta es obligatorio."
        if (limpio.length < 3) return "$etiqueta debe tener al menos 3 caracteres."
        if (limpio.all { it.isDigit() }) return "$etiqueta no puede contener solo números."
        return null
    }

    /** Valida el correo electrónico en tiempo real. */
    fun validarCorreo(correo: String): String? {
        val limpio = correo.trim()
        if (limpio.isEmpty()) return "Ingresa un correo electrónico."
        if (!esCorreoValido(limpio)) return "Usa un formato válido (ej. nombre@dominio.cl)."
        return null
    }

    /** Valida el teléfono de contacto en tiempo real. */
    fun validarTelefono(telefono: String): String? {
        val limpio = telefono.trim()
        if (limpio.isEmpty()) return "Ingresa un teléfono de contacto."
        if (!esTelefonoValido(limpio)) return "El teléfono debe contener entre 8 y 12 dígitos."
        return null
    }

    /**
     * Valida política mínima de seguridad de contraseña:
     * al menos 6 caracteres, combinando letras y números.
     */
    fun validarContrasenia(contrasenia: String): String? {
        val limpia = contrasenia.trim()
        if (limpia.isEmpty()) return "Ingresa una contraseña."
        if (limpia.length < 6) return "La contraseña debe tener al menos 6 caracteres."
        if (!limpia.any { it.isLetter() } || !limpia.any { it.isDigit() }) {
            return "Incluye al menos una letra y un número."
        }
        return null
    }

    /** Valida que la confirmación coincida exactamente con la contraseña nueva. */
    fun validarConfirmacionContrasenia(contrasenia: String, confirmacion: String): String? {
        if (confirmacion.isBlank()) return "Confirma tu contraseña."
        if (contrasenia.trim() != confirmacion.trim()) return "Las contraseñas no coinciden."
        return null
    }

    /** Valida código temporal de recuperación de 6 dígitos usando Regex. */
    fun validarCodigoOtp(codigo: String): String? {
        val limpio = codigo.trim()
        if (limpio.isEmpty()) return "Ingresa el código de verificación de 6 dígitos."
        if (!REGEX_OTP.matches(limpio)) return "El código debe tener exactamente 6 dígitos numéricos."
        return null
    }

    /** Valida dirección de entrega o domicilio del cliente. */
    fun validarDireccion(direccion: String): String? {
        val limpia = direccion.trim()
        if (limpia.isEmpty()) return "Ingresa la dirección de entrega."
        if (limpia.length < 5) return "La dirección debe tener al menos 5 caracteres."
        return null
    }

    /** Valida texto numérico de cantidad contra [RANGO_CANTIDAD] (`1..100`). */
    fun validarCantidadTexto(cantidadTexto: String): String? {
        val limpia = cantidadTexto.trim()
        if (limpia.isEmpty()) return "Ingresa una cantidad (${RANGO_CANTIDAD.first} a ${RANGO_CANTIDAD.last})."
        val valor = limpia.toIntOrNull()
            ?: return "Ingresa un número entero válido."
        if (valor !in RANGO_CANTIDAD) {
            return "La cantidad debe estar entre ${RANGO_CANTIDAD.first} y ${RANGO_CANTIDAD.last}."
        }
        return null
    }

    /** Valida precio de producto del catálogo contra [RANGO_PRECIO_CLP]. */
    fun validarPrecioTexto(precioTexto: String): String? {
        val limpia = precioTexto.trim().replace(".", "").replace(",", "")
        if (limpia.isEmpty()) return "Ingresa el precio en CLP."
        val valor = limpia.toIntOrNull()
            ?: return "El precio debe ser un número entero válido."
        if (valor !in RANGO_PRECIO_CLP) {
            return "El precio debe estar entre ${RANGO_PRECIO_CLP.first.clp()} y ${RANGO_PRECIO_CLP.last.clp()}."
        }
        return null
    }

    /** Valida distancia del repartidor contra [RANGO_DISTANCIA_KM]. */
    fun validarDistanciaKmTexto(distanciaTexto: String): String? {
        val limpia = distanciaTexto.trim().replace(",", ".")
        if (limpia.isEmpty()) return "Ingresa la distancia en km."
        val valor = limpia.toDoubleOrNull()
            ?: return "Ingresa una distancia numérica válida (ej. 1.5)."
        if (valor !in RANGO_DISTANCIA_KM) {
            return "La distancia debe estar entre 0.1 y 30.0 km."
        }
        return null
    }

    /** Valida que una pizza tenga al menos 2 ingredientes listados separados por coma. */
    fun validarIngredientesTexto(ingredientesTexto: String): String? {
        val lista = ingredientesTexto.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lista.size < 2) return "Ingresa al menos 2 ingredientes separados por coma."
        return null
    }

    /** Valida longitud máxima de notas u observaciones del pedido. */
    fun validarObservaciones(observaciones: String): String? {
        if (observaciones.length > MAX_OBSERVACIONES) {
            return "Las notas no pueden superar los $MAX_OBSERVACIONES caracteres."
        }
        return null
    }
}
