package com.example.pizzeriaeft.model

/**
 * Estado operativo en tiempo real de un repartidor.
 */
enum class EstadoRepartidor(val etiqueta: String) {
    DISPONIBLE("Disponible"),
    EN_RUTA("En ruta"),
    DESCANSO("Descanso")
}

/**
 * Modela un repartidor de la pizzería para coordinar asignaciones y entregas puntuales.
 */
data class Repartidor(
    val id: String,
    val nombre: String,
    val telefono: String,
    val zona: String,
    val distanciaKm: Double,
    val vehiculo: String = "Moto térmica",
    val estado: EstadoRepartidor = EstadoRepartidor.DISPONIBLE,
    val entregasCompletadas: Int = 0
) {
    /** Indica si el repartidor puede recibir un pedido inmediatamente. */
    val disponible: Boolean
        get() = estado == EstadoRepartidor.DISPONIBLE

    fun obtenerIdentificacion(): String =
        "$nombre ($vehiculo · $zona · ${"%.1f".format(distanciaKm)} km)"
}
