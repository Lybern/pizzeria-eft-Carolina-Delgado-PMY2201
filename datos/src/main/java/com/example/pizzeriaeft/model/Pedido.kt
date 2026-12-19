package com.example.pizzeriaeft.model

import com.example.pizzeriaeft.util.FormatoFecha
import com.example.pizzeriaeft.util.Promociones
import com.example.pizzeriaeft.util.clp
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Máquina de estados oficial del ciclo de vida de un pedido de pizzería.
 */
enum class EstadoPedido(
    val etiqueta: String,
    val etapa: Int,
    val descripcion: String
) {
    EN_PREPARACION("En preparación", 1, "Amasado artesanal y horneado a 480°"),
    LISTO("Listo", 2, "Recién salido del horno, listo para despacho"),
    EN_CAMINO("En camino", 3, "Repartidor en ruta hacia el domicilio"),
    ENTREGADO("Entregado", 4, "Pedido entregado y confirmado"),
    CANCELADO("Cancelado", 0, "Pedido anulado antes de la entrega");

    /** Retorna el siguiente estado válido o `null` si ya está en estado terminal. */
    fun siguiente(): EstadoPedido? = when (this) {
        EN_PREPARACION -> LISTO
        LISTO -> EN_CAMINO
        EN_CAMINO -> ENTREGADO
        ENTREGADO, CANCELADO -> null
    }

    val esActivo: Boolean
        get() = this == EN_PREPARACION || this == LISTO || this == EN_CAMINO

    val puedeAvanzar: Boolean
        get() = siguiente() != null

    val puedeCancelar: Boolean
        get() = this == EN_PREPARACION || this == LISTO

    val progresoFraccion: Float
        get() = when (this) {
            EN_PREPARACION -> 0.25f
            LISTO -> 0.50f
            EN_CAMINO -> 0.78f
            ENTREGADO -> 1.0f
            CANCELADO -> 0.0f
        }
}

/**
 * Modalidad de entrega solicitada por el cliente.
 */
enum class ModalidadEntrega(
    val etiqueta: String,
    val tiempoEstimado: String,
    val recargoEnvio: Int
) {
    EXPRESS("Express 25 min", "20-30 min", 1990),
    RETIRO_HORNO("Retiro en Horno", "15 min", 0)
}

/**
 * Detalle individual de una pizza personalizada dentro de un pedido:
 * tipo de pizza, tamaño, masa, ingredientes extra y cantidad.
 */
data class ItemPedido(
    val pizza: PizzaProducto,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA,
    val masa: TipoMasaFavorita = TipoMasaFavorita.MASA_MADRE,
    val ingredientesExtra: List<String> = emptyList(),
    val cantidad: Int = 1
) {
    init {
        require(cantidad in 1..100) { "La cantidad por ítem debe estar entre 1 y 100." }
    }

    val costoExtrasUnitario: Int
        get() = ingredientesExtra.size * PRECIO_EXTRA_CLP

    val precioUnitario: Int
        get() = pizza.precioPorTamano(tamano) + costoExtrasUnitario

    val subtotalItem: Int
        get() = precioUnitario * cantidad

    /** Retorna la lista expandida de ingredientes necesarios para descontar del inventario. */
    fun ingredientesConsumidos(): List<String> {
        val porUnidad = pizza.ingredientes + ingredientesExtra
        return buildList {
            repeat(cantidad) { addAll(porUnidad) }
        }
    }

    fun resumenLinea(): String {
        val extras = if (ingredientesExtra.isNotEmpty()) {
            " + Extras: ${ingredientesExtra.joinToString(", ")}"
        } else ""
        return "${pizza.nombre} (${tamano.etiqueta}, ${masa.etiqueta}) x$cantidad$extras"
    }

    companion object {
        const val PRECIO_EXTRA_CLP = 990
        val EXTRAS_DISPONIBLES: List<String> = listOf(
            "Extra Mozzarella",
            "Pepperoni",
            "Champiñones",
            "Albahaca Fresca",
            "Aceitunas Negras",
            "Miel Picante",
            "Rúcula Silvestre",
            "Jamón Artesanal"
        )
    }
}

/**
 * Evento auditado dentro de la línea de tiempo / historial de actividades de un pedido.
 */
data class EventoPedido(
    val id: String = UUID.randomUUID().toString(),
    val estado: EstadoPedido,
    val descripcion: String,
    val actor: String,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

/**
 * Entidad principal de Pedido de la pizzería.
 *
 * Incluye:
 * - Cálculo automático de descuentos acumulados (temporada por `ClosedRange<LocalDate>`,
 *   productos `@Promocionable` y volumen > 3 unidades), envío e IVA 19%.
 * - **Sobrecarga del operador `+`** (`pedidoA + pedidoB`) para fusionar dos pedidos del mismo cliente.
 * - **Declaraciones de desestructuración** (`val (cliente, items, total) = pedido`).
 * - **Historial cronológico de eventos** ([historialEventos]) para seguimiento en tiempo real.
 */
data class Pedido(
    val id: String = UUID.randomUUID().toString(),
    val cliente: Cliente,
    val items: List<ItemPedido>,
    val modalidadEntrega: ModalidadEntrega = ModalidadEntrega.EXPRESS,
    val direccionEntrega: String = cliente.direccion,
    val preferenciasEntrega: String = "",
    val estado: EstadoPedido = EstadoPedido.EN_PREPARACION,
    val repartidor: Repartidor? = null,
    val fecha: LocalDate = LocalDate.now(),
    val creadoEpochMs: Long = System.currentTimeMillis(),
    val actualizadoEpochMs: Long = creadoEpochMs,
    val historialEventos: List<EventoPedido> = emptyList()
) {
    init {
        require(items.isNotEmpty()) { "Un pedido debe contener al menos una pizza o combo." }
    }

    /** Código corto legible para mostrar en tarjetas, notificaciones y deep links. */
    val codigoCorto: String
        get() = id.replace("-", "").take(6).uppercase()

    /** Cantidad total de pizzas/combos en el pedido. */
    val cantidadTotalPizzas: Int
        get() = items.sumOf { it.cantidad }

    /** Suma bruta de todos los ítems antes de descuentos e IVA. */
    val subtotalItems: Int
        get() = items.sumOf { it.subtotalItem }

    /** Descuento de temporada (15%) cuando la [fecha] cae dentro de [Promociones.PERIODO_PROMOCION]. */
    val descuentoTemporada: Int
        get() = if (Promociones.estaEnTemporada(fecha)) {
            (subtotalItems * (Promociones.DESCUENTO_TEMPORADA_PORCENTAJE / 100.0)).roundToInt()
        } else 0

    /** Descuento adicional por productos marcados con `@Promocionable`. */
    val descuentoPromocionable: Int
        get() = items.sumOf { item ->
            val pct = item.pizza.porcentajePromocionEfectivo()
            if (pct > 0) (item.subtotalItem * (pct / 100.0)).roundToInt() else 0
        }

    /** Descuento por volumen (10%) cuando el pedido supera 3 pizzas. */
    val descuentoVolumen: Int
        get() = if (cantidadTotalPizzas > Promociones.UMBRAL_VOLUMEN_PIZZAS) {
            (subtotalItems * (Promociones.DESCUENTO_VOLUMEN_PORCENTAJE / 100.0)).roundToInt()
        } else 0

    /** Suma total de descuentos aplicados (tope 45% del subtotal para coherencia comercial). */
    val totalDescuentos: Int
        get() = (descuentoTemporada + descuentoPromocionable + descuentoVolumen)
            .coerceAtMost((subtotalItems * 0.45).roundToInt())

    /** Costo de envío según modalidad (gratis en retiro o pedidos VIP/superiores a $25.000). */
    val costoEnvio: Int
        get() = when {
            modalidadEntrega == ModalidadEntrega.RETIRO_HORNO -> 0
            subtotalItems >= 25_000 -> 0
            else -> modalidadEntrega.recargoEnvio
        }

    val baseImponible: Int
        get() = (subtotalItems - totalDescuentos).coerceAtLeast(0)

    val iva: Int
        get() = (baseImponible * Promociones.TASA_IVA).roundToInt()

    val total: Int
        get() = baseImponible + iva + costoEnvio

    val progreso: Float
        get() = estado.progresoFraccion

    /**
     * Sobrecarga del operador `+` para combinar dos pedidos activos del mismo cliente
     * en una sola orden unificada, fusionando ítems, preferencias e historial.
     */
    operator fun plus(otro: Pedido): Pedido {
        require(this.cliente == otro.cliente) {
            "Solo se pueden fusionar pedidos pertenecientes al mismo cliente."
        }
        require(this.estado.esActivo && otro.estado.esActivo) {
            "Solo se pueden fusionar pedidos activos."
        }

        val preferenciasFusionadas = listOf(this.preferenciasEntrega, otro.preferenciasEntrega)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" | ")

        val ahora = System.currentTimeMillis()
        val eventoFusion = EventoPedido(
            estado = this.estado,
            descripcion = "Pedidos #${this.codigoCorto} y #${otro.codigoCorto} fusionados mediante operador '+'",
            actor = "Sistema PizzeriaApp",
            timestampEpochMs = ahora
        )

        return Pedido(
            cliente = this.cliente,
            items = this.items + otro.items,
            modalidadEntrega = this.modalidadEntrega,
            direccionEntrega = this.direccionEntrega,
            preferenciasEntrega = preferenciasFusionadas,
            estado = this.estado,
            repartidor = this.repartidor ?: otro.repartidor,
            fecha = maxOf(this.fecha, otro.fecha),
            creadoEpochMs = minOf(this.creadoEpochMs, otro.creadoEpochMs),
            actualizadoEpochMs = ahora,
            historialEventos = this.historialEventos + otro.historialEventos + eventoFusion
        )
    }

    /** Comprobante estructurado para compartir vía Intent implícito `ACTION_SEND`. */
    fun resumenParaCompartir(): String = buildString {
        appendLine("PizzeriaApp · Artisan Leña — Comprobante #$codigoCorto")
        appendLine("Fecha: ${FormatoFecha.fechaCorta(fecha)} | Estado: ${estado.etiqueta}")
        appendLine("Cliente: ${cliente.nombre} (${cliente.telefono})")
        appendLine("Entrega: ${modalidadEntrega.etiqueta} — $direccionEntrega")
        if (preferenciasEntrega.isNotBlank()) {
            appendLine("Preferencias: $preferenciasEntrega")
        }
        repartidor?.let {
            appendLine("Repartidor: ${it.nombre} (${it.vehiculo})")
        }
        appendLine("Detalle ($cantidadTotalPizzas unidades):")
        items.forEach { item ->
            appendLine(" • ${item.resumenLinea()} = ${item.subtotalItem.clp()}")
        }
        appendLine("Subtotal: ${subtotalItems.clp()}")
        if (totalDescuentos > 0) appendLine("Descuentos: -${totalDescuentos.clp()}")
        appendLine("IVA (19%): ${iva.clp()}")
        if (costoEnvio > 0) appendLine("Envío Express: ${costoEnvio.clp()}") else appendLine("Envío: Gratis")
        appendLine("TOTAL: ${total.clp()}")
        append("Seguimiento directo: pizzeria://pedido/$codigoCorto")
    }
}
