package com.example.pizzeriaeft.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

private val LOCALE_CHILE: Locale = Locale.forLanguageTag("es-CL")
private val FORMATO_FECHA_CORTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val FORMATO_FECHA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

/**
 * Formatea un monto entero como moneda chilena (ej. `12990.clp()` -> `"$ 12.990"`).
 */
fun Int.clp(): String {
    val formato = NumberFormat.getIntegerInstance(LOCALE_CHILE)
    return "$ ${formato.format(this)}"
}

/**
 * Formatea un monto decimal redondeado al peso chileno (ej. `15490.4.clp()` -> `"$ 15.490"`).
 */
fun Double.clp(): String {
    val formato = NumberFormat.getIntegerInstance(LOCALE_CHILE)
    return "$ ${formato.format(this.roundToLong())}"
}

/**
 * Utilidades de formateo de fechas y marcas de tiempo seguras para concurrencia (`java.time`).
 */
object FormatoFecha {
    fun fechaCorta(fecha: LocalDate): String = fecha.format(FORMATO_FECHA_CORTA)

    fun fechaHora(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zona).format(FORMATO_FECHA_HORA)

    fun hora(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zona).format(FORMATO_HORA)
}
