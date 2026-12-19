package com.example.pizzeriaeft.repository

import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.ComboFamiliar
import com.example.pizzeriaeft.model.ImagenPizzaKey
import com.example.pizzeriaeft.model.InsumoInventario
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.PizzaPromocional
import com.example.pizzeriaeft.model.esPromocionable
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Criterios de ordenamiento del catálogo de pizzas y combos.
 */
enum class OrdenCatalogo(val etiqueta: String) {
    DESTACADAS("Destacadas"),
    PRECIO_ASC("Menor precio"),
    PRECIO_DESC("Mayor precio"),
    NOMBRE_ASC("Nombre A–Z")
}

/**
 * Contrato de acceso a datos para el catálogo de pizzas/combos y el inventario de ingredientes.
 */
interface CatalogoRepository {
    val productos: StateFlow<List<PizzaProducto>>
    val inventario: StateFlow<List<InsumoInventario>>

    fun obtenerTodos(): List<PizzaProducto>
    fun buscarPorId(id: Int): PizzaProducto?

    fun crearProducto(
        nombre: String,
        subtitulo: String,
        descripcion: String,
        precioBase: Int,
        ingredientes: List<String>,
        categoria: CategoriaPizza,
        imagenKey: ImagenPizzaKey = ImagenPizzaKey.WELCOME,
        insignia: String = "Artesanal",
        descuentoEspecialPorcentaje: Int = 0
    ): PizzaProducto

    fun actualizarProducto(
        id: Int,
        nombre: String,
        subtitulo: String,
        descripcion: String,
        precioBase: Int,
        ingredientes: List<String>,
        categoria: CategoriaPizza,
        imagenKey: ImagenPizzaKey,
        insignia: String,
        disponible: Boolean,
        descuentoEspecialPorcentaje: Int
    ): PizzaProducto

    fun eliminarProducto(id: Int): Boolean

    fun filtrarYOrdenar(
        consulta: String = "",
        categoria: CategoriaPizza? = null,
        soloPromocionables: Boolean = false,
        orden: OrdenCatalogo = OrdenCatalogo.DESTACADAS
    ): List<PizzaProducto>

    /** Verifica disponibilidad y descuenta ingredientes; lanza [PizzeriaException.StockInsuficienteException] si faltan. */
    fun verificarYDescontarStock(ingredientesRequeridos: List<String>)

    /** Repone unidades de un ingrediente existente o crea uno nuevo en inventario. */
    fun reponerInsumo(nombreInsumo: String, cantidad: Int): InsumoInventario

    fun reiniciarDatosBase()
}

/**
 * Implementación reactiva local de [CatalogoRepository].
 */
object CatalogoRepositoryLocal : CatalogoRepository {

    private var siguienteId = 100
    private val _productos = MutableStateFlow(crearSemillaProductos())
    override val productos: StateFlow<List<PizzaProducto>> = _productos.asStateFlow()

    private val _inventario = MutableStateFlow(crearSemillaInventario())
    override val inventario: StateFlow<List<InsumoInventario>> = _inventario.asStateFlow()

    override fun obtenerTodos(): List<PizzaProducto> = _productos.value

    override fun buscarPorId(id: Int): PizzaProducto? =
        _productos.value.find { it.id == id }

    override fun crearProducto(
        nombre: String,
        subtitulo: String,
        descripcion: String,
        precioBase: Int,
        ingredientes: List<String>,
        categoria: CategoriaPizza,
        imagenKey: ImagenPizzaKey,
        insignia: String,
        descuentoEspecialPorcentaje: Int
    ): PizzaProducto {
        Validaciones.validarNombre(nombre, "El nombre de la pizza")?.let {
            throw PizzeriaException.ValidacionException("nombre", it)
        }
        if (precioBase !in Validaciones.RANGO_PRECIO_CLP) {
            throw PizzeriaException.ValidacionException(
                "precio",
                "El precio debe estar entre ${Validaciones.RANGO_PRECIO_CLP.first} y ${Validaciones.RANGO_PRECIO_CLP.last} CLP."
            )
        }
        val ingLimpios = ingredientes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (ingLimpios.size < 2) {
            throw PizzeriaException.ValidacionException(
                "ingredientes",
                "Ingresa al menos 2 ingredientes para la pizza."
            )
        }
        val descuentoSeguro = descuentoEspecialPorcentaje.coerceIn(0, 40)

        val nuevo = PizzaProducto(
            id = siguienteId++,
            nombre = nombre.trim(),
            subtitulo = subtitulo.trim().ifBlank { "Receta artesanal al horno de leña" },
            descripcion = descripcion.trim().ifBlank { "Preparada con masa madre 48h y horneada a 480°." },
            precioBase = precioBase,
            ingredientes = ingLimpios,
            categoria = categoria,
            imagenKey = imagenKey,
            insignia = insignia.trim().ifBlank { if (descuentoSeguro > 0) "OFERTA -$descuentoSeguro%" else "ARTISAN" },
            descuentoEspecialPorcentaje = descuentoSeguro,
            etiquetaPromocion = if (descuentoSeguro > 0) "Oferta Especial -$descuentoSeguro%" else null
        )

        // Prevención de duplicados mediante equals()/hashCode() (nombre + categoría)
        if (nuevo in _productos.value.toSet()) {
            throw PizzeriaException.EntidadDuplicadaException(
                entidad = "Producto",
                mensaje = "Ya existe '${nuevo.nombre}' en la categoría ${categoria.etiqueta}."
            )
        }

        _productos.value = _productos.value + nuevo
        return nuevo
    }

    override fun actualizarProducto(
        id: Int,
        nombre: String,
        subtitulo: String,
        descripcion: String,
        precioBase: Int,
        ingredientes: List<String>,
        categoria: CategoriaPizza,
        imagenKey: ImagenPizzaKey,
        insignia: String,
        disponible: Boolean,
        descuentoEspecialPorcentaje: Int
    ): PizzaProducto {
        val actual = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Producto",
            mensaje = "No se encontró el producto seleccionado."
        )
        Validaciones.validarNombre(nombre, "El nombre de la pizza")?.let {
            throw PizzeriaException.ValidacionException("nombre", it)
        }
        if (precioBase !in Validaciones.RANGO_PRECIO_CLP) {
            throw PizzeriaException.ValidacionException("precio", "El precio está fuera del rango permitido.")
        }
        val ingLimpios = ingredientes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (ingLimpios.size < 2) {
            throw PizzeriaException.ValidacionException("ingredientes", "Ingresa al menos 2 ingredientes.")
        }

        val duplicado = _productos.value.any {
            it.id != id && it.nombre.equals(nombre.trim(), ignoreCase = true) && it.categoria == categoria
        }
        if (duplicado) {
            throw PizzeriaException.EntidadDuplicadaException(
                entidad = "Producto",
                mensaje = "Ya existe otra pizza llamada '${nombre.trim()}' en ${categoria.etiqueta}."
            )
        }

        val descSeguro = descuentoEspecialPorcentaje.coerceIn(0, 40)
        val actualizado = actual.copyProducto(
            nombre = nombre.trim(),
            subtitulo = subtitulo.trim().ifBlank { actual.subtitulo },
            descripcion = descripcion.trim().ifBlank { actual.descripcion },
            precioBase = precioBase,
            ingredientes = ingLimpios,
            categoria = categoria,
            imagenKey = imagenKey,
            insignia = insignia.trim().ifBlank { actual.insignia },
            disponible = disponible,
            descuentoEspecialPorcentaje = descSeguro,
            etiquetaPromocion = if (descSeguro > 0) "Oferta Especial -$descSeguro%" else null
        )

        _productos.value = _productos.value.map { if (it.id == id) actualizado else it }
        return actualizado
    }

    override fun eliminarProducto(id: Int): Boolean {
        if (_productos.value.none { it.id == id }) {
            throw PizzeriaException.EntidadNoEncontradaException(
                entidad = "Producto",
                mensaje = "No se encontró la pizza que intentas eliminar."
            )
        }
        _productos.value = _productos.value.filterNot { it.id == id }
        return true
    }

    override fun filtrarYOrdenar(
        consulta: String,
        categoria: CategoriaPizza?,
        soloPromocionables: Boolean,
        orden: OrdenCatalogo
    ): List<PizzaProducto> {
        val texto = consulta.trim()
        val filtrados = _productos.value.filter { p ->
            val okCat = categoria == null || p.categoria == categoria
            val okPromo = !soloPromocionables || p.esPromocionable()
            val okTexto = texto.isEmpty() ||
                p.nombre.contains(texto, ignoreCase = true) ||
                p.subtitulo.contains(texto, ignoreCase = true) ||
                p.descripcion.contains(texto, ignoreCase = true) ||
                p.ingredientes.any { it.contains(texto, ignoreCase = true) }
            okCat && okPromo && okTexto
        }

        return when (orden) {
            OrdenCatalogo.DESTACADAS -> filtrados.sortedByDescending { it.porcentajePromocionEfectivo() * 10 + it.calificacion }
            OrdenCatalogo.PRECIO_ASC -> filtrados.sortedBy { it.precioBase }
            OrdenCatalogo.PRECIO_DESC -> filtrados.sortedByDescending { it.precioBase }
            OrdenCatalogo.NOMBRE_ASC -> filtrados.sortedBy { it.nombre.lowercase() }
        }
    }

    override fun verificarYDescontarStock(ingredientesRequeridos: List<String>) {
        val conteoRequerido: Map<String, Int> = ingredientesRequeridos.groupingBy { it }.eachCount()
        val mapaActual: MutableMap<String, InsumoInventario> =
            _inventario.value.associateBy { it.nombre }.toMutableMap()

        val faltantes = mutableMapOf<String, Int>()
        for ((ingrediente, req) in conteoRequerido) {
            val insumo = mapaActual[ingrediente] ?: continue
            if (insumo.cantidad < req) {
                faltantes[ingrediente] = req - insumo.cantidad
            }
        }

        if (faltantes.isNotEmpty()) {
            val detalle = faltantes.entries.joinToString(", ") { (k, v) -> "$k (faltan $v)" }
            throw PizzeriaException.StockInsuficienteException(
                faltantes = faltantes,
                mensaje = "Inventario insuficiente para preparar el pedido: $detalle. Repón stock en Menú & Bodega."
            )
        }

        for ((ingrediente, req) in conteoRequerido) {
            val insumo = mapaActual[ingrediente] ?: continue
            mapaActual[ingrediente] = insumo.copy(cantidad = (insumo.cantidad - req).coerceAtLeast(0))
        }
        _inventario.value = mapaActual.values.toList()
    }

    override fun reponerInsumo(nombreInsumo: String, cantidad: Int): InsumoInventario {
        if (!Validaciones.esCantidadValida(cantidad)) {
            throw PizzeriaException.ValidacionException(
                "cantidad",
                "La reposición debe estar entre ${Validaciones.RANGO_CANTIDAD.first} y ${Validaciones.RANGO_CANTIDAD.last} unidades."
            )
        }
        val limpio = nombreInsumo.trim()
        val existente = _inventario.value.find { it.nombre.equals(limpio, ignoreCase = true) }
        val resultado = if (existente != null) {
            val actualizado = existente.copy(cantidad = (existente.cantidad + cantidad).coerceAtMost(500))
            _inventario.value = _inventario.value.map {
                if (it.nombre.equals(limpio, ignoreCase = true)) actualizado else it
            }
            actualizado
        } else {
            val nuevo = InsumoInventario(nombre = limpio, cantidad = cantidad)
            _inventario.value = _inventario.value + nuevo
            nuevo
        }
        return resultado
    }

    override fun reiniciarDatosBase() {
        siguienteId = 100
        _productos.value = crearSemillaProductos()
        _inventario.value = crearSemillaInventario()
    }

    private fun crearSemillaProductos(): List<PizzaProducto> = listOf(
        PizzaPromocional(
            id = 1,
            nombre = "Margherita di Bufala",
            subtitulo = "D.O.P. Napoli · Masa Madre 48h",
            descripcion = "Pomodoro San Marzano bio aplastado a mano, mozzarella di bufala campana, albahaca fresca genovesa y aceite extravirgen toscano.",
            precioBase = 12_990,
            ingredientes = listOf("Masa Madre", "Pomodoro San Marzano", "Mozzarella Bufala", "Albahaca Fresca"),
            categoria = CategoriaPizza.ROJAS,
            imagenKey = ImagenPizzaKey.MARGHERITA,
            insignia = "SELECCIÓN MAESTRO -10%",
            calificacion = 4.9
        ),
        PizzaProducto(
            id = 2,
            nombre = "Quattro Formaggi al Tartufo",
            subtitulo = "Bianca Gourmet · Trufa Negra Piamontesa",
            descripcion = "Base crema de fontina alpina, fior di latte fundido, gorgonzola suave, lajas de Parmigiano Reggiano 24 meses y carpaccio de trufa negra.",
            precioBase = 15_490,
            ingredientes = listOf("Masa Madre", "Fior di Latte", "Queso Gorgonzola", "Trufa Negra"),
            categoria = CategoriaPizza.BIANCHE,
            imagenKey = ImagenPizzaKey.QUATTRO_FORMAGGI,
            insignia = "EXCLUSIVO CHEF",
            calificacion = 4.9
        ),
        PizzaProducto(
            id = 3,
            nombre = "Diavola Rustica & Miel Picante",
            subtitulo = "Picante Equilibrado · Miel de Habanero",
            descripcion = "Salami soppressata artesanal crujiente tostado a 480°, pomodoro bio, fior di latte y glaseado tibio de miel silvestre especiada.",
            precioBase = 14_290,
            ingredientes = listOf("Masa Madre", "Pomodoro San Marzano", "Fior di Latte", "Pepperoni", "Miel Picante"),
            categoria = CategoriaPizza.ESPECIALES,
            imagenKey = ImagenPizzaKey.DIAVOLA,
            insignia = "SPICY / FAVORITA",
            calificacion = 4.8
        ),
        PizzaProducto(
            id = 4,
            nombre = "Prosciutto & Stracciatella",
            subtitulo = "Frescura Suprema · Rúcula Silvestre",
            descripcion = "Masa con borde alveolar gigante, corazón cremoso de stracciatella fresca, láminas de prosciutto di Parma 24 meses y rúcula al limón.",
            precioBase = 16_890,
            ingredientes = listOf("Masa Madre", "Pomodoro San Marzano", "Fior di Latte", "Prosciutto", "Rúcula Silvestre"),
            categoria = CategoriaPizza.ESPECIALES,
            imagenKey = ImagenPizzaKey.PROSCIUTTO,
            insignia = "MADURACIÓN 24 MESES",
            calificacion = 5.0
        ),
        PizzaProducto(
            id = 5,
            nombre = "Ortolana del Huerto",
            subtitulo = "Vegetariana · Asado a la Leña",
            descripcion = "Vegetales de estación asados en piedra volcánica, champiñones portobello, aceitunas negras, mozzarella fresca y orégano orgánico.",
            precioBase = 11_990,
            ingredientes = listOf("Masa Madre", "Pomodoro San Marzano", "Mozzarella Bufala", "Champiñones", "Albahaca Fresca"),
            categoria = CategoriaPizza.VEGETARIANAS,
            imagenKey = ImagenPizzaKey.WELCOME,
            insignia = "100% ORGÁNICA",
            calificacion = 4.7
        ),
        ComboFamiliar(
            id = 6,
            nombre = "Combo Familiar Artisan Leña",
            subtitulo = "2 Pizzas Medianas + Focaccia Romero + Bebida",
            descripcion = "Ideal para compartir: Margherita di Bufala + Diavola Rustica con focaccia recién horneada al romero y bebida 1.5L.",
            precioBase = 23_990,
            ingredientes = listOf("Masa Madre", "Pomodoro San Marzano", "Fior di Latte", "Pepperoni", "Albahaca Fresca"),
            imagenKey = ImagenPizzaKey.MARGHERITA,
            insignia = "COMBO FAMILIAR -15%",
            calificacion = 4.9
        )
    )

    private fun crearSemillaInventario(): List<InsumoInventario> = listOf(
        InsumoInventario("Masa Madre", 32, minimoAlerta = 8),
        InsumoInventario("Pomodoro San Marzano", 28, minimoAlerta = 8),
        InsumoInventario("Mozzarella Bufala", 22, minimoAlerta = 6),
        InsumoInventario("Fior di Latte", 24, minimoAlerta = 6),
        InsumoInventario("Pepperoni", 18, minimoAlerta = 5),
        InsumoInventario("Albahaca Fresca", 20, minimoAlerta = 5),
        InsumoInventario("Champiñones", 14, minimoAlerta = 5),
        InsumoInventario("Prosciutto", 10, minimoAlerta = 4),
        InsumoInventario("Trufa Negra", 4, minimoAlerta = 5), // En alerta intencional para demostrar alertas de inventario
        InsumoInventario("Miel Picante", 12, minimoAlerta = 4),
        InsumoInventario("Rúcula Silvestre", 12, minimoAlerta = 4),
        InsumoInventario("Queso Gorgonzola", 10, minimoAlerta = 4)
    )
}
