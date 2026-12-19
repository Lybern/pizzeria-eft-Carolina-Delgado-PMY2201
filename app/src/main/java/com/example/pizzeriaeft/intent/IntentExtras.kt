package com.example.pizzeriaeft.intent

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/**
 * Centraliza claves de Intents explícitos, acciones de Services/Broadcasts,
 * esquema de deep links (`pizzeria://pedido/...`) y helpers seguros para Intents implícitos.
 *
 * Usar constantes únicas evita errores de coincidencia entre `putExtra` y `getStringExtra`.
 */
object IntentExtras {
    private const val TAG = "IntentExtras"

    // Claves de Intents explícitos entre Activities
    const val EXTRA_CLIENTE_ID = "com.example.pizzeriaeft.EXTRA_CLIENTE_ID"
    const val EXTRA_PIZZA_ID = "com.example.pizzeriaeft.EXTRA_PIZZA_ID"
    const val EXTRA_FILTRO_ESTADO = "com.example.pizzeriaeft.EXTRA_FILTRO_ESTADO"
    const val EXTRA_PEDIDO_CODIGO = "com.example.pizzeriaeft.EXTRA_PEDIDO_CODIGO"
    const val EXTRA_TEXTO_COMPARTIDO = "com.example.pizzeriaeft.EXTRA_TEXTO_COMPARTIDO"

    // Extras y acciones del Service de notificaciones automáticas
    const val ACCION_NOTIFICAR_PEDIDO = "com.example.pizzeriaeft.ACCION_NOTIFICAR_PEDIDO"
    const val ACCION_NOTIFICAR_PROMOCION = "com.example.pizzeriaeft.ACCION_NOTIFICAR_PROMOCION"
    const val ACCION_NOTIFICAR_OTP = "com.example.pizzeriaeft.ACCION_NOTIFICAR_OTP"
    const val ACCION_SINCRONIZAR_PEDIDOS = "com.example.pizzeriaeft.ACCION_SINCRONIZAR_PEDIDOS"

    const val EXTRA_PEDIDO_CLIENTE = "com.example.pizzeriaeft.EXTRA_PEDIDO_CLIENTE"
    const val EXTRA_PEDIDO_CORREO = "com.example.pizzeriaeft.EXTRA_PEDIDO_CORREO"
    const val EXTRA_PEDIDO_ESTADO = "com.example.pizzeriaeft.EXTRA_PEDIDO_ESTADO"
    const val EXTRA_PEDIDO_TOTAL = "com.example.pizzeriaeft.EXTRA_PEDIDO_TOTAL"
    const val EXTRA_PEDIDO_DIRECCION = "com.example.pizzeriaeft.EXTRA_PEDIDO_DIRECCION"
    const val EXTRA_PEDIDO_REPARTIDOR = "com.example.pizzeriaeft.EXTRA_PEDIDO_REPARTIDOR"
    const val EXTRA_ES_EN_CAMINO = "com.example.pizzeriaeft.EXTRA_ES_EN_CAMINO"

    const val EXTRA_PROMO_TITULO = "com.example.pizzeriaeft.EXTRA_PROMO_TITULO"
    const val EXTRA_PROMO_MENSAJE = "com.example.pizzeriaeft.EXTRA_PROMO_MENSAJE"
    const val EXTRA_OTP_CORREO = "com.example.pizzeriaeft.EXTRA_OTP_CORREO"
    const val EXTRA_OTP_CODIGO = "com.example.pizzeriaeft.EXTRA_OTP_CODIGO"
    const val EXTRA_ORIGEN_SYNC = "com.example.pizzeriaeft.EXTRA_ORIGEN_SYNC"

    // Acción de Broadcast interno para confirmar alertas procesadas por el Service
    const val ACCION_BROADCAST_PEDIDO_ACTUALIZADO = "com.example.pizzeriaeft.ACTION_PEDIDO_ACTUALIZADO"

    // Deep link registrado en SeguimientoPedidosActivity
    const val SCHEME_PEDIDO = "pizzeria"
    const val HOST_PEDIDO = "pedido"

    /** Construye la URI de acceso directo `pizzeria://pedido/<codigoCorto>`. */
    fun construirUriPedido(codigoCorto: String): Uri =
        Uri.parse("$SCHEME_PEDIDO://$HOST_PEDIDO/${codigoCorto.trim()}")

    /**
     * Comparte un comprobante o reporte exportado mediante Intent implícito `ACTION_SEND`
     * envuelto en `Intent.createChooser` con protección ante `ActivityNotFoundException`.
     */
    fun compartirTexto(context: Context, asunto: String, contenido: String): Boolean {
        val intentCompartir = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, asunto)
            putExtra(Intent.EXTRA_TEXT, contenido)
        }
        val chooser = Intent.createChooser(intentCompartir, "Compartir con...")
        return try {
            context.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No se encontró aplicación para compartir texto: ${e.message}")
            false
        }
    }

    /**
     * Abre el marcador telefónico (`ACTION_DIAL`) con el teléfono de un cliente o repartidor.
     * No requiere permiso `CALL_PHONE`, respetando buenas prácticas de privacidad Android.
     */
    fun llamarContacto(context: Context, telefono: String): Boolean {
        val limpio = telefono.filter { it.isDigit() || it == '+' }
        if (limpio.isBlank()) return false
        val intentLlamar = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$limpio"))
        return try {
            context.startActivity(intentLlamar)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No se encontró marcador telefónico disponible: ${e.message}")
            false
        }
    }

    /**
     * Lanza el Intent implícito `ACTION_VIEW` con esquema personalizado `pizzeria://pedido/{codigo}`.
     */
    fun abrirEnlaceConfirmacionPedido(context: Context, codigoCorto: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, construirUriPedido(codigoCorto))
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No se pudo resolver el enlace pizzeria://pedido/$codigoCorto: ${e.message}")
            false
        }
    }
}
