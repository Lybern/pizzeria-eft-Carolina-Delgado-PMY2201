package com.example.pizzeriaeft.util

import java.time.LocalDate

/**
 * Reglas de negocio centralizadas para promociones temporales (`ClosedRange<LocalDate>`),
 * descuentos por volumen y condiciones predefinidas para disparo de alertas automáticas.
 */
object Promociones {
    val FECHA_INICIO_PROMO: LocalDate = LocalDate.now().minusDays(3)
    val FECHA_FIN_PROMO: LocalDate = LocalDate.now().plusDays(14)

    /** Rango cerrado de fechas vigentes para la campaña promocional de temporada. */
    val PERIODO_PROMOCION: ClosedRange<LocalDate> = FECHA_INICIO_PROMO..FECHA_FIN_PROMO

    /** Descuento de temporada aplicado sobre el subtotal cuando la fecha cae en [PERIODO_PROMOCION]. */
    const val DESCUENTO_TEMPORADA_PORCENTAJE = 15

    /** Cantidad mínima de pizzas para activar descuento automático por volumen (> 3 unidades). */
    const val UMBRAL_VOLUMEN_PIZZAS = 3

    /** Porcentaje de descuento automático por volumen cuando el pedido supera [UMBRAL_VOLUMEN_PIZZAS]. */
    const val DESCUENTO_VOLUMEN_PORCENTAJE = 10

    /** Tasa estándar de IVA en Chile (19%). */
    const val TASA_IVA = 0.19

    /** Evalúa mediante el operador `in` si [fecha] está dentro de la ventana promocional. */
    fun estaEnTemporada(fecha: LocalDate = LocalDate.now()): Boolean =
        fecha in PERIODO_PROMOCION

    /** Descripción legible del periodo promocional vigente para mostrar en UI y comprobantes. */
    fun descripcionVigencia(): String =
        "${FormatoFecha.fechaCorta(FECHA_INICIO_PROMO)} al ${FormatoFecha.fechaCorta(FECHA_FIN_PROMO)}"

    /**
     * Condición predefinida para emitir alertas automáticas de promoción:
     * aplica si estamos en temporada vigente o si el cliente acumula 2 o más pedidos (lealtad).
     */
    fun evaluarMensajePromocionAutomatica(
        fecha: LocalDate = LocalDate.now(),
        pedidosPreviosCliente: Int = 0
    ): String? = when {
        pedidosPreviosCliente >= 2 ->
            "¡Beneficio Cliente Frecuente! Tienes 15% DCTO de temporada + prioridad Express en tu próximo pedido."
        estaEnTemporada(fecha) ->
            "Semana Napoli Brava activa (${descripcionVigencia()}): $DESCUENTO_TEMPORADA_PORCENTAJE% DCTO automático en todos tus pedidos."
        else -> null
    }
}
