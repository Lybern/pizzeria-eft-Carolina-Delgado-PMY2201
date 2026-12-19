package com.example.pizzeriaeft.model

import java.util.UUID

/**
 * Clasificación de notificaciones automáticas del sistema.
 */
enum class TipoNotificacion(val etiqueta: String) {
    ESTADO_PEDIDO("Estado de pedido"),
    RECORDATORIO_ENTREGA("Recordatorio entrega"),
    PROMOCION("Promoción"),
    SEGURIDAD("Seguridad"),
    SISTEMA("Sistema")
}

/**
 * Registro persistido en la bandeja interna de notificaciones automáticas para clientes y personal.
 * Cuando [destinatarioCorreo] es `null`, la notificación aplica a todos los clientes (ej. promo masiva).
 */
data class NotificacionApp(
    val id: String = UUID.randomUUID().toString(),
    val destinatarioCorreo: String?,
    val titulo: String,
    val mensaje: String,
    val tipo: TipoNotificacion,
    val codigoPedido: String? = null,
    val leida: Boolean = false,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

/**
 * Elemento del inventario de ingredientes de la pizzería.
 */
data class InsumoInventario(
    val nombre: String,
    val cantidad: Int,
    val minimoAlerta: Int = 6
) {
    val estadoStock: String
        get() = when {
            cantidad <= 0 -> "Agotado"
            cantidad <= minimoAlerta -> "Stock bajo"
            else -> "Óptimo"
        }

    val requiereReposicion: Boolean
        get() = cantidad <= minimoAlerta
}

/**
 * Resumen consolidado y reactivo para el panel principal de la pizzería.
 */
data class ResumenPizzeria(
    val totalClientes: Int = 0,
    val clientesVip: Int = 0,
    val totalPedidos: Int = 0,
    val pedidosEnPreparacion: Int = 0,
    val pedidosEnCamino: Int = 0,
    val pedidosEntregados: Int = 0,
    val repartidoresDisponibles: Int = 0,
    val totalRepartidores: Int = 0,
    val ventasTotales: Int = 0,
    val insumosEnAlerta: Int = 0,
    val ultimoClienteNombre: String = "Sin registros",
    val ultimoPedidoCodigo: String = "—"
)
