package com.example.pizzeriaeft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.EstadoRepartidor
import com.example.pizzeriaeft.model.ImagenPizzaKey
import com.example.pizzeriaeft.model.InsumoInventario
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.Repartidor
import com.example.pizzeriaeft.repository.CatalogoRepository
import com.example.pizzeriaeft.repository.OrdenCatalogo
import com.example.pizzeriaeft.repository.RepartidorRepository
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SubseccionCatalogo(val etiqueta: String) {
    PIZZAS("Catálogo Pizzas"),
    REPARTIDORES("Repartidores"),
    INVENTARIO("Inventario")
}

data class CatalogoLogisticaUiState(
    val subseccion: SubseccionCatalogo = SubseccionCatalogo.PIZZAS,
    // Filtros catálogo
    val consultaPizza: String = "",
    val categoriaFiltro: CategoriaPizza? = null,
    val soloPromos: Boolean = false,
    val ordenCatalogo: OrdenCatalogo = OrdenCatalogo.DESTACADAS,
    // Formulario Pizza CRUD
    val formularioPizzaAbierto: Boolean = false,
    val editandoPizzaId: Int? = null,
    val pizzaNombre: String = "",
    val pizzaSubtitulo: String = "",
    val pizzaDescripcion: String = "",
    val pizzaPrecioTexto: String = "",
    val pizzaIngredientesTexto: String = "Masa Madre, Pomodoro San Marzano, Fior di Latte",
    val pizzaCategoria: CategoriaPizza = CategoriaPizza.ROJAS,
    val pizzaImagen: ImagenPizzaKey = ImagenPizzaKey.MARGHERITA,
    val pizzaDescuentoTexto: String = "0",
    // Formulario Repartidor CRUD
    val formularioRepartidorAbierto: Boolean = false,
    val repNombre: String = "",
    val repTelefono: String = "",
    val repZona: String = "",
    val repDistanciaTexto: String = "1.5",
    val repVehiculo: String = "Moto térmica",
    // Estado global
    val cargando: Boolean = false,
    val mensajeCarga: String = "",
    val mensajeEstado: String = "",
    val esError: Boolean = false
) {
    val errorPizzaNombre: String? get() = if (pizzaNombre.isNotEmpty()) Validaciones.validarNombre(pizzaNombre, "El nombre") else null
    val errorPizzaPrecio: String? get() = if (pizzaPrecioTexto.isNotEmpty()) Validaciones.validarPrecioTexto(pizzaPrecioTexto) else null
    val errorPizzaIngredientes: String? get() = if (pizzaIngredientesTexto.isNotEmpty()) Validaciones.validarIngredientesTexto(pizzaIngredientesTexto) else null
    val formularioPizzaValido: Boolean
        get() = Validaciones.validarNombre(pizzaNombre) == null &&
            Validaciones.validarPrecioTexto(pizzaPrecioTexto) == null &&
            Validaciones.validarIngredientesTexto(pizzaIngredientesTexto) == null

    val errorRepNombre: String? get() = if (repNombre.isNotEmpty()) Validaciones.validarNombre(repNombre, "El nombre") else null
    val errorRepTelefono: String? get() = if (repTelefono.isNotEmpty()) Validaciones.validarTelefono(repTelefono) else null
    val errorRepDistancia: String? get() = if (repDistanciaTexto.isNotEmpty()) Validaciones.validarDistanciaKmTexto(repDistanciaTexto) else null
    val formularioRepValido: Boolean
        get() = Validaciones.validarNombre(repNombre) == null &&
            Validaciones.validarTelefono(repTelefono) == null &&
            repZona.trim().length >= 3 &&
            Validaciones.validarDistanciaKmTexto(repDistanciaTexto) == null
}

/**
 * ViewModel para CRUD del catálogo de pizzas, gestión de repartidores y reposición de inventario.
 */
class CatalogoLogisticaViewModel(
    private val catalogoRepository: CatalogoRepository,
    private val repartidorRepository: RepartidorRepository,
    private val demoraSimuladaMs: Long = 280L,
    flowDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) : ViewModel() {

    private val flujoScope = CoroutineScope(SupervisorJob() + flowDispatcher)

    private val _uiState = MutableStateFlow(CatalogoLogisticaUiState())
    val uiState: StateFlow<CatalogoLogisticaUiState> = _uiState.asStateFlow()

    val pizzasFiltradas: StateFlow<List<PizzaProducto>> = combine(
        catalogoRepository.productos,
        _uiState
    ) { _, e ->
        catalogoRepository.filtrarYOrdenar(
            consulta = e.consultaPizza,
            categoria = e.categoriaFiltro,
            soloPromocionables = e.soloPromos,
            orden = e.ordenCatalogo
        )
    }.stateIn(flujoScope, SharingStarted.Eagerly, catalogoRepository.obtenerTodos())

    val repartidores: StateFlow<List<Repartidor>> = repartidorRepository.repartidores
    val inventario: StateFlow<List<InsumoInventario>> = catalogoRepository.inventario

    fun cambiarSubseccion(s: SubseccionCatalogo) = _uiState.update { it.copy(subseccion = s) }
    fun onConsultaPizzaChange(v: String) = _uiState.update { it.copy(consultaPizza = v) }
    fun onCategoriaFiltroChange(c: CategoriaPizza?) = _uiState.update { it.copy(categoriaFiltro = c) }
    fun onSoloPromosChange(activo: Boolean) = _uiState.update { it.copy(soloPromos = activo) }
    fun onOrdenCatalogoChange(o: OrdenCatalogo) = _uiState.update { it.copy(ordenCatalogo = o) }

    fun onPizzaNombreChange(v: String) = _uiState.update { it.copy(pizzaNombre = v) }
    fun onPizzaSubtituloChange(v: String) = _uiState.update { it.copy(pizzaSubtitulo = v) }
    fun onPizzaDescripcionChange(v: String) = _uiState.update { it.copy(pizzaDescripcion = v) }
    fun onPizzaPrecioChange(v: String) = _uiState.update { it.copy(pizzaPrecioTexto = v.filter { c -> c.isDigit() }) }
    fun onPizzaIngredientesChange(v: String) = _uiState.update { it.copy(pizzaIngredientesTexto = v) }
    fun onPizzaCategoriaChange(c: CategoriaPizza) = _uiState.update { it.copy(pizzaCategoria = c) }
    fun onPizzaImagenChange(img: ImagenPizzaKey) = _uiState.update { it.copy(pizzaImagen = img) }
    fun onPizzaDescuentoChange(v: String) = _uiState.update { it.copy(pizzaDescuentoTexto = v.filter { c -> c.isDigit() }.take(2)) }

    fun abrirFormularioNuevaPizza() {
        _uiState.update {
            it.copy(
                formularioPizzaAbierto = true,
                editandoPizzaId = null,
                pizzaNombre = "",
                pizzaSubtitulo = "",
                pizzaDescripcion = "",
                pizzaPrecioTexto = "",
                pizzaIngredientesTexto = "Masa Madre, Pomodoro San Marzano, Fior di Latte",
                pizzaCategoria = CategoriaPizza.ROJAS,
                pizzaImagen = ImagenPizzaKey.MARGHERITA,
                pizzaDescuentoTexto = "0",
                mensajeEstado = "",
                esError = false
            )
        }
    }

    fun cargarPizzaParaEdicion(pizza: PizzaProducto) {
        _uiState.update {
            it.copy(
                formularioPizzaAbierto = true,
                editandoPizzaId = pizza.id,
                pizzaNombre = pizza.nombre,
                pizzaSubtitulo = pizza.subtitulo,
                pizzaDescripcion = pizza.descripcion,
                pizzaPrecioTexto = pizza.precioBase.toString(),
                pizzaIngredientesTexto = pizza.ingredientes.joinToString(", "),
                pizzaCategoria = pizza.categoria,
                pizzaImagen = pizza.imagenKey,
                pizzaDescuentoTexto = pizza.descuentoEspecialPorcentaje.toString(),
                mensajeEstado = "",
                esError = false
            )
        }
    }

    fun cerrarFormularioPizza() = _uiState.update { it.copy(formularioPizzaAbierto = false, editandoPizzaId = null) }

    fun guardarPizza() {
        viewModelScope.launch { ejecutarGuardarPizza() }
    }

    internal suspend fun ejecutarGuardarPizza(): PizzaProducto? {
        val e = _uiState.value
        val esEdicion = e.editandoPizzaId != null
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Guardando receta en el catálogo...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val precio = e.pizzaPrecioTexto.toIntOrNull()
                ?: throw PizzeriaException.ValidacionException("precio", "Ingresa un precio válido en CLP.")
            val descuento = e.pizzaDescuentoTexto.toIntOrNull() ?: 0
            val ingredientes = e.pizzaIngredientesTexto.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            val guardada = if (esEdicion) {
                catalogoRepository.actualizarProducto(
                    id = e.editandoPizzaId!!,
                    nombre = e.pizzaNombre,
                    subtitulo = e.pizzaSubtitulo,
                    descripcion = e.pizzaDescripcion,
                    precioBase = precio,
                    ingredientes = ingredientes,
                    categoria = e.pizzaCategoria,
                    imagenKey = e.pizzaImagen,
                    insignia = if (descuento > 0) "OFERTA -$descuento%" else "DE LA CASA",
                    disponible = true,
                    descuentoEspecialPorcentaje = descuento
                )
            } else {
                catalogoRepository.crearProducto(
                    nombre = e.pizzaNombre,
                    subtitulo = e.pizzaSubtitulo,
                    descripcion = e.pizzaDescripcion,
                    precioBase = precio,
                    ingredientes = ingredientes,
                    categoria = e.pizzaCategoria,
                    imagenKey = e.pizzaImagen,
                    descuentoEspecialPorcentaje = descuento
                )
            }
            _uiState.update {
                it.copy(
                    formularioPizzaAbierto = false,
                    editandoPizzaId = null,
                    mensajeEstado = if (esEdicion) "'${guardada.nombre}' actualizada." else "'${guardada.nombre}' agregada al menú.",
                    esError = false
                )
            }
            guardada
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun eliminarPizza(id: Int) {
        viewModelScope.launch { ejecutarEliminarPizza(id) }
    }

    internal suspend fun ejecutarEliminarPizza(id: Int): Boolean {
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Eliminando producto...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            catalogoRepository.eliminarProducto(id)
            _uiState.update { it.copy(mensajeEstado = "Producto eliminado del catálogo.", esError = false) }
            true
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            false
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    // --- Repartidores ---
    fun toggleFormularioRepartidor(abierto: Boolean) = _uiState.update { it.copy(formularioRepartidorAbierto = abierto) }
    fun onRepNombreChange(v: String) = _uiState.update { it.copy(repNombre = v) }
    fun onRepTelefonoChange(v: String) = _uiState.update { it.copy(repTelefono = v) }
    fun onRepZonaChange(v: String) = _uiState.update { it.copy(repZona = v) }
    fun onRepDistanciaChange(v: String) = _uiState.update { it.copy(repDistanciaTexto = v) }
    fun onRepVehiculoChange(v: String) = _uiState.update { it.copy(repVehiculo = v) }

    fun crearRepartidor() {
        viewModelScope.launch { ejecutarCrearRepartidor() }
    }

    internal suspend fun ejecutarCrearRepartidor(): Repartidor? {
        val e = _uiState.value
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Registrando repartidor...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val dist = e.repDistanciaTexto.replace(",", ".").toDoubleOrNull()
                ?: throw PizzeriaException.ValidacionException("distancia", "Ingresa una distancia numérica válida.")
            val rep = repartidorRepository.crear(
                nombre = e.repNombre,
                telefono = e.repTelefono,
                zona = e.repZona,
                distanciaKm = dist,
                vehiculo = e.repVehiculo
            )
            _uiState.update {
                it.copy(
                    formularioRepartidorAbierto = false,
                    repNombre = "",
                    repTelefono = "",
                    repZona = "",
                    repDistanciaTexto = "1.5",
                    mensajeEstado = "Repartidor '${rep.nombre}' agregado a la flota.",
                    esError = false
                )
            }
            rep
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun cambiarEstadoRepartidor(id: String, nuevoEstado: EstadoRepartidor) {
        try {
            val act = repartidorRepository.cambiarEstado(id, nuevoEstado)
            _uiState.update { it.copy(mensajeEstado = "${act.nombre} ahora está: ${act.estado.etiqueta}.", esError = false) }
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
        }
    }

    fun eliminarRepartidor(id: String) {
        try {
            repartidorRepository.eliminar(id)
            _uiState.update { it.copy(mensajeEstado = "Repartidor eliminado de la flota.", esError = false) }
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
        }
    }

    // --- Inventario ---
    fun reponerInsumo(nombreInsumo: String, cantidad: Int = 10) {
        try {
            val rep = catalogoRepository.reponerInsumo(nombreInsumo, cantidad)
            _uiState.update {
                it.copy(
                    mensajeEstado = "Reposición registrada: ${rep.nombre} ahora tiene ${rep.cantidad} unidades (${rep.estadoStock}).",
                    esError = false
                )
            }
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
        }
    }

    fun limpiarMensaje() = _uiState.update { it.copy(mensajeEstado = "", esError = false) }

    override fun onCleared() {
        super.onCleared()
        flujoScope.cancel()
    }
}
