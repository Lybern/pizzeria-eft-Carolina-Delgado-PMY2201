package com.example.pizzeriaeft.model

import com.example.pizzeriaeft.util.clp
import kotlin.math.roundToInt

/**
 * Anotación personalizada con retención en tiempo de ejecución (`RUNTIME`) para marcar
 * clases de pizzas o combos elegibles para descuentos promocionales especiales.
 *
 * Protegida por `app/src/main/keepRules/rules.keep` frente a optimización R8.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Promocionable(
    val descuento: Int = 10,
    val etiqueta: String = "Oferta Especial"
)

/**
 * Categorías oficiales del catálogo de PizzeriaApp · Artisan Leña.
 */
enum class CategoriaPizza(val etiqueta: String) {
    ROJAS("Pizzas Rojas"),
    BIANCHE("Bianche"),
    ESPECIALES("Especiales Chef"),
    VEGETARIANAS("Vegetarianas"),
    COMBOS("Combos")
}

/**
 * Tamaños seleccionables al personalizar una pizza en el pedido.
 */
enum class TamanoPizza(
    val etiqueta: String,
    val diametro: String,
    val porciones: Int,
    val factorPrecio: Double
) {
    PERSONAL("Personal", "24 cm", 4, 0.80),
    MEDIANA("Mediana", "33 cm", 8, 1.00),
    FAMILIAR("Familiar", "42 cm", 12, 1.35)
}

/**
 * Clave lógica de recurso visual desacoplada de Android (`R.drawable`), manteniendo
 * el módulo `:datos` 100% Kotlin puro y testeable en JVM sin emulador.
 */
enum class ImagenPizzaKey(val etiqueta: String) {
    MARGHERITA("Margherita di Bufala"),
    QUATTRO_FORMAGGI("Quattro Formaggi"),
    DIAVOLA("Diavola Rustica"),
    PROSCIUTTO("Prosciutto & Stracciatella"),
    WELCOME("Artesanal del Horno")
}

/**
 * Entidad de producto del catálogo de la pizzería.
 *
 * Implementa igualdad estructural (`==` mediante `equals()` y `hashCode()`) basada en
 * `nombre + categoria` para evitar registros duplicados en el catálogo.
 */
open class PizzaProducto(
    val id: Int,
    val nombre: String,
    val subtitulo: String,
    val descripcion: String,
    val precioBase: Int,
    val ingredientes: List<String>,
    val categoria: CategoriaPizza,
    val imagenKey: ImagenPizzaKey = ImagenPizzaKey.MARGHERITA,
    val insignia: String = "Masa Madre 48h",
    val calificacion: Double = 4.9,
    val disponible: Boolean = true,
    val descuentoEspecialPorcentaje: Int = 0,
    val etiquetaPromocion: String? = null
) {
    init {
        require(precioBase > 0) { "El precio base debe ser positivo." }
        require(ingredientes.isNotEmpty()) { "La pizza debe declarar al menos un ingrediente." }
    }

    /** Calcula el precio según el [tamano] seleccionado redondeado a la decena más cercana. */
    fun precioPorTamano(tamano: TamanoPizza): Int {
        val calculado = (precioBase * tamano.factorPrecio).roundToInt()
        return ((calculado + 5) / 10) * 10
    }

    /**
     * Obtiene el porcentaje de descuento promocional combinando la anotación `@Promocionable`
     * (consultada de forma liviana con Java Reflection sin `kotlin-reflect`) o el porcentaje configurado.
     */
    fun porcentajePromocionEfectivo(): Int {
        val anot = this.anotacionPromocion()
        return maxOf(descuentoEspecialPorcentaje, anot?.descuento ?: 0)
    }

    /** Etiqueta promocional visible en el catálogo si el producto califica para oferta. */
    fun etiquetaPromocionEfectiva(): String? =
        etiquetaPromocion?.takeIf { it.isNotBlank() } ?: this.anotacionPromocion()?.etiqueta

    /** Indica si el producto tiene alguna promoción activa (anotación o porcentaje). */
    fun tienePromocionActiva(): Boolean = porcentajePromocionEfectivo() > 0

    open fun detallarProducto(): String {
        val promo = etiquetaPromocionEfectiva()?.let { " [$it]" } ?: ""
        return "[${categoria.etiqueta}] $nombre - ${precioBase.clp()}$promo | Ingredientes: ${ingredientes.joinToString(", ")}"
    }

    fun copyProducto(
        id: Int = this.id,
        nombre: String = this.nombre,
        subtitulo: String = this.subtitulo,
        descripcion: String = this.descripcion,
        precioBase: Int = this.precioBase,
        ingredientes: List<String> = this.ingredientes,
        categoria: CategoriaPizza = this.categoria,
        imagenKey: ImagenPizzaKey = this.imagenKey,
        insignia: String = this.insignia,
        calificacion: Double = this.calificacion,
        disponible: Boolean = this.disponible,
        descuentoEspecialPorcentaje: Int = this.descuentoEspecialPorcentaje,
        etiquetaPromocion: String? = this.etiquetaPromocion
    ): PizzaProducto = PizzaProducto(
        id = id,
        nombre = nombre,
        subtitulo = subtitulo,
        descripcion = descripcion,
        precioBase = precioBase,
        ingredientes = ingredientes,
        categoria = categoria,
        imagenKey = imagenKey,
        insignia = insignia,
        calificacion = calificacion,
        disponible = disponible,
        descuentoEspecialPorcentaje = descuentoEspecialPorcentaje,
        etiquetaPromocion = etiquetaPromocion
    )

    /** Sobrecarga de igualdad: dos productos son el mismo ítem si coinciden en nombre y categoría. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PizzaProducto) return false
        return this.nombre.equals(other.nombre, ignoreCase = true) &&
            this.categoria == other.categoria
    }

    override fun hashCode(): Int {
        var result = nombre.lowercase().hashCode()
        result = 31 * result + categoria.hashCode()
        return result
    }

    override fun toString(): String = "[${categoria.etiqueta}] $nombre (${precioBase.clp()})"
}

/** Función de extensión que consulta la anotación `@Promocionable` en tiempo de ejecución. */
fun PizzaProducto.anotacionPromocion(): Promocionable? =
    this::class.java.getAnnotation(Promocionable::class.java)

/** Indica si el producto está marcado con `@Promocionable` o tiene descuento promocional. */
fun PizzaProducto.esPromocionable(): Boolean =
    this.anotacionPromocion() != null || this.descuentoEspecialPorcentaje > 0

/** Pizza destacada con promoción automática del 10% mediante `@Promocionable`. */
@Promocionable(descuento = 10, etiqueta = "Selección Maestro -10%")
class PizzaPromocional(
    id: Int,
    nombre: String,
    subtitulo: String,
    descripcion: String,
    precioBase: Int,
    ingredientes: List<String>,
    categoria: CategoriaPizza = CategoriaPizza.ROJAS,
    imagenKey: ImagenPizzaKey = ImagenPizzaKey.MARGHERITA,
    insignia: String = "SELECCIÓN MAESTRO",
    calificacion: Double = 4.9,
    disponible: Boolean = true
) : PizzaProducto(
    id = id,
    nombre = nombre,
    subtitulo = subtitulo,
    descripcion = descripcion,
    precioBase = precioBase,
    ingredientes = ingredientes,
    categoria = categoria,
    imagenKey = imagenKey,
    insignia = insignia,
    calificacion = calificacion,
    disponible = disponible,
    descuentoEspecialPorcentaje = 10,
    etiquetaPromocion = "Selección Maestro -10%"
)

/** Combo familiar con promoción automática del 15% mediante `@Promocionable`. */
@Promocionable(descuento = 15, etiqueta = "Combo Familiar -15%")
class ComboFamiliar(
    id: Int,
    nombre: String,
    subtitulo: String,
    descripcion: String,
    precioBase: Int,
    ingredientes: List<String>,
    imagenKey: ImagenPizzaKey = ImagenPizzaKey.WELCOME,
    insignia: String = "COMBO AHORRO",
    calificacion: Double = 4.9,
    disponible: Boolean = true
) : PizzaProducto(
    id = id,
    nombre = nombre,
    subtitulo = subtitulo,
    descripcion = descripcion,
    precioBase = precioBase,
    ingredientes = ingredientes,
    categoria = CategoriaPizza.COMBOS,
    imagenKey = imagenKey,
    insignia = insignia,
    calificacion = calificacion,
    disponible = disponible,
    descuentoEspecialPorcentaje = 15,
    etiquetaPromocion = "Combo Familiar -15%"
)
