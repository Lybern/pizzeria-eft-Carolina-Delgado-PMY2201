package com.example.pizzeriaeft.model

/**
 * Clasificación comercial para organizar clientes por categoría y habilitar filtros avanzados.
 */
enum class CategoriaCliente(val etiqueta: String) {
    VIP("VIP"),
    FRECUENTE("Frecuente"),
    NUEVO("Nuevo")
}

/**
 * Preferencia de masa artesanal heredada del sistema de diseño Stitch de la pizzería.
 */
enum class TipoMasaFavorita(val etiqueta: String, val detalle: String) {
    MASA_MADRE("Masa Madre", "Clásica 48h"),
    BORDE_ALVEOLAR("Borde Alveolar", "Alta hidratación"),
    INTEGRAL_GRANO("Integral Grano", "Molino de piedra")
}

/**
 * Entidad principal de Cliente de la pizzería.
 *
 * Implementa:
 * - **Desestructuración posicional** (`val (nombre, correo, telefono, direccion) = cliente`).
 * - **Igualdad estructural y `hashCode()`** por correo electrónico (sin distinguir mayúsculas)
 *   para prevenir duplicados en colecciones `Set` y en el repositorio.
 */
class Cliente(
    val id: String,
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String,
    val preferenciasCompra: String = "Sin preferencias especiales",
    val masaFavorita: TipoMasaFavorita = TipoMasaFavorita.MASA_MADRE,
    val categoria: CategoriaCliente = CategoriaCliente.NUEVO,
    val pedidosRealizados: Int = 0,
    val fechaRegistroEpochMs: Long = System.currentTimeMillis()
) {
    /** Operadores de desestructuración posicional (Semana 3). */
    operator fun component1(): String = nombre
    operator fun component2(): String = correo
    operator fun component3(): String = telefono
    operator fun component4(): String = direccion

    /** Crea una copia inmutable actualizando los campos solicitados. */
    fun copy(
        id: String = this.id,
        nombre: String = this.nombre,
        telefono: String = this.telefono,
        correo: String = this.correo,
        direccion: String = this.direccion,
        preferenciasCompra: String = this.preferenciasCompra,
        masaFavorita: TipoMasaFavorita = this.masaFavorita,
        categoria: CategoriaCliente = this.categoria,
        pedidosRealizados: Int = this.pedidosRealizados,
        fechaRegistroEpochMs: Long = this.fechaRegistroEpochMs
    ): Cliente = Cliente(
        id = id,
        nombre = nombre,
        telefono = telefono,
        correo = correo,
        direccion = direccion,
        preferenciasCompra = preferenciasCompra,
        masaFavorita = masaFavorita,
        categoria = categoria,
        pedidosRealizados = pedidosRealizados,
        fechaRegistroEpochMs = fechaRegistroEpochMs
    )

    /** Resumen legible de la ficha del cliente. */
    fun obtenerFichaResumen(): String =
        "$nombre · ${categoria.etiqueta} | $telefono | $direccion | Masa: ${masaFavorita.etiqueta}"

    /** Dos clientes se consideran duplicados si comparten el mismo correo (case-insensitive). */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Cliente) return false
        return this.correo.equals(other.correo, ignoreCase = true)
    }

    override fun hashCode(): Int = correo.lowercase().hashCode()

    override fun toString(): String =
        "Cliente(id='$id', nombre='$nombre', correo='$correo', categoria=${categoria.etiqueta})"
}
