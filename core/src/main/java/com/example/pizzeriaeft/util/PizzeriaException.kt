package com.example.pizzeriaeft.util

/**
 * Jerarquía sellada de excepciones de dominio para PizzeriaApp · Artisan Leña.
 *
 * Permite capturar y diferenciar cada tipo de fallo operativo o de validación
 * mediante `try / catch` específicos sin provocar cierres inesperados de la app,
 * entregando siempre mensajes claros y accionables para guiar al usuario.
 *
 * @property mensajeUsuario Descripción legible y orientada al usuario final.
 */
sealed class PizzeriaException(
    val mensajeUsuario: String,
    cause: Throwable? = null
) : RuntimeException(mensajeUsuario, cause) {

    /** Error en validación de formularios o datos de entrada. */
    class ValidacionException(
        val campo: String,
        mensaje: String
    ) : PizzeriaException(mensaje)

    /** Error al autenticar credenciales, cuentas bloqueadas o acceso no autorizado. */
    class AutenticacionException(
        mensaje: String
    ) : PizzeriaException(mensaje)

    /** Error durante el proceso de recuperación o restablecimiento de contraseña. */
    class RecuperacionException(
        mensaje: String
    ) : PizzeriaException(mensaje)

    /** Intento de registrar una entidad duplicada (por correo o nombre+categoría). */
    class EntidadDuplicadaException(
        val entidad: String,
        mensaje: String
    ) : PizzeriaException(mensaje)

    /** Consulta o edición sobre un registro inexistente. */
    class EntidadNoEncontradaException(
        val entidad: String,
        mensaje: String
    ) : PizzeriaException(mensaje)

    /** Falta de ingredientes en inventario para preparar un pedido. */
    class StockInsuficienteException(
        val faltantes: Map<String, Int>,
        mensaje: String
    ) : PizzeriaException(mensaje)

    /** Intento de ejecutar una transición inválida en la máquina de estados del pedido. */
    class TransicionEstadoException(
        val estadoActual: String,
        mensaje: String
    ) : PizzeriaException(mensaje)

    /** Problema operativo de despacho (ej. sin repartidores disponibles). */
    class LogisticaException(
        mensaje: String
    ) : PizzeriaException(mensaje)
}
