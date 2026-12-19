package com.example.pizzeriaeft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.ItemPedido
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.Repartidor
import com.example.pizzeriaeft.model.TamanoPizza
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.CatalogoRepository
import com.example.pizzeriaeft.repository.ClienteRepository
import com.example.pizzeriaeft.repository.OrdenPedido
import com.example.pizzeriaeft.repository.PedidoRepository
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

/**
 * Estado unificado para seguimiento de pedidos, filtros avanzados y creación/personalización.
 */
data class PedidosUiState(
    // Filtros avanzados de lista
    val consulta: String = "",
    val estadoFiltro: EstadoPedido? = null,
    val modalidadFiltro: ModalidadEntrega? = null,
    val clienteCorreoRestriccion: String? = null,
    val orden: OrdenPedido = OrdenPedido.RECIENTES,
    val codigoDestacado: String? = null,
    // Carrito y formulario de nuevo pedido personalizado
    val clienteSeleccionadoId: String? = null,
    val pizzaSeleccionadaId: Int? = null,
    val tamanoSeleccionado: TamanoPizza = TamanoPizza.MEDIANA,
    val masaSeleccionada: TipoMasaFavorita = TipoMasaFavorita.MASA_MADRE,
    val extrasSeleccionados: Set<String> = emptySet(),
    val cantidadTexto: String = "1",
    val modalidadEntrega: ModalidadEntrega = ModalidadEntrega.EXPRESS,
    val direccionEntrega: String = "",
    val preferenciasEntrega: String = "",
    val itemsCarrito: List<ItemPedido> = emptyList(),
    val ultimoPedidoConfirmado: Pedido? = null,
    // Feedback y carga
    val cargando: Boolean = false,
    val mensajeCarga: String = "",
    val mensajeEstado: String = "",
    val esError: Boolean = false
) {
    val errorDireccion: String?
        get() = if (modalidadEntrega == ModalidadEntrega.EXPRESS && direccionEntrega.isNotEmpty()) {
            Validaciones.validarDireccion(direccionEntrega)
        } else null

    val errorCantidad: String?
        get() = if (cantidadTexto.isNotEmpty()) Validaciones.validarCantidadTexto(cantidadTexto) else null

    val errorPreferencias: String?
        get() = Validaciones.validarObservaciones(preferenciasEntrega)

    val cantidadTotalCarrito: Int
        get() = itemsCarrito.sumOf { it.cantidad }

    val subtotalCarritoEstimado: Int
        get() = itemsCarrito.sumOf { it.subtotalItem }

    val puedeConfirmarCarrito: Boolean
        get() = itemsCarrito.isNotEmpty() &&
            (modalidadEntrega == ModalidadEntrega.RETIRO_HORNO || Validaciones.validarDireccion(direccionEntrega) == null) &&
            errorPreferencias == null
}

/**
 * ViewModel para creación personalizada de pedidos, seguimiento en tiempo real,
 * historial de eventos, coordinación de repartidores, fusión `+` y filtros avanzados.
 */
class PedidosViewModel(
    private val pedidoRepository: PedidoRepository,
    private val clienteRepository: ClienteRepository,
    private val catalogoRepository: CatalogoRepository,
    private val repartidorRepository: RepartidorRepository,
    private val demoraSimuladaMs: Long = 320L,
    flowDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) : ViewModel() {

    private val flujoScope = CoroutineScope(SupervisorJob() + flowDispatcher)

    private val _uiState = MutableStateFlow(
        PedidosUiState(
            clienteSeleccionadoId = clienteRepository.obtenerTodos().firstOrNull()?.id,
            pizzaSeleccionadaId = catalogoRepository.obtenerTodos().firstOrNull()?.id,
            direccionEntrega = clienteRepository.obtenerTodos().firstOrNull()?.direccion ?: ""
        )
    )
    val uiState: StateFlow<PedidosUiState> = _uiState.asStateFlow()

    val clientes: StateFlow<List<Cliente>> = clienteRepository.clientes
    val pizzas: StateFlow<List<PizzaProducto>> = catalogoRepository.productos
    val repartidores: StateFlow<List<Repartidor>> = repartidorRepository.repartidores

    val pedidosFiltrados: StateFlow<List<Pedido>> = combine(
        pedidoRepository.pedidos,
        _uiState
    ) { _, e ->
        pedidoRepository.filtrarYOrdenar(
            consulta = e.consulta,
            estado = e.estadoFiltro,
            modalidad = e.modalidadFiltro,
            clienteCorreo = e.clienteCorreoRestriccion,
            orden = e.orden
        )
    }.stateIn(flujoScope, SharingStarted.Eagerly, pedidoRepository.obtenerTodos())

    // --- Filtros avanzados ---
    fun onConsultaChange(v: String) = _uiState.update { it.copy(consulta = v) }
    fun onEstadoFiltroChange(est: EstadoPedido?) = _uiState.update { it.copy(estadoFiltro = est) }
    fun onModalidadFiltroChange(mod: ModalidadEntrega?) = _uiState.update { it.copy(modalidadFiltro = mod) }
    fun onOrdenChange(ord: OrdenPedido) = _uiState.update { it.copy(orden = ord) }
    fun fijarFiltroCliente(correo: String?) = _uiState.update { it.copy(clienteCorreoRestriccion = correo) }
    fun limpiarFiltros() = _uiState.update {
        it.copy(consulta = "", estadoFiltro = null, modalidadFiltro = null, orden = OrdenPedido.RECIENTES)
    }

    /** Precarga filtros o código destacado desde Intents explícitos o deep links `pizzeria://pedido/{codigo}`. */
    fun aplicarParametrosSeguimiento(filtroEstadoTexto: String?, codigoPedido: String?) {
        val estado = filtroEstadoTexto?.let { runCatching { EstadoPedido.valueOf(it) }.getOrNull() }
        _uiState.update {
            it.copy(
                estadoFiltro = estado,
                codigoDestacado = codigoPedido?.trim()?.uppercase(),
                consulta = codigoPedido?.trim() ?: it.consulta
            )
        }
    }

    /** Precarga datos de cliente, pizza o texto compartido (`ACTION_SEND`) en `NuevoPedidoActivity`. */
    fun precargarDesdeIntent(clienteId: String?, pizzaId: Int, textoExterno: String?) {
        val cliente = clienteId?.let { clienteRepository.buscarPorId(it) }
            ?: clienteRepository.obtenerTodos().firstOrNull()
        val pizza = if (pizzaId > 0) catalogoRepository.buscarPorId(pizzaId) else catalogoRepository.obtenerTodos().firstOrNull()
        _uiState.update { actual ->
            actual.copy(
                clienteSeleccionadoId = cliente?.id ?: actual.clienteSeleccionadoId,
                pizzaSeleccionadaId = pizza?.id ?: actual.pizzaSeleccionadaId,
                direccionEntrega = cliente?.direccion ?: actual.direccionEntrega,
                masaSeleccionada = cliente?.masaFavorita ?: actual.masaSeleccionada,
                preferenciasEntrega = textoExterno?.take(Validaciones.MAX_OBSERVACIONES) ?: actual.preferenciasEntrega
            )
        }
    }

    // --- Personalizador de Pizza y Carrito ---
    fun seleccionarCliente(clienteId: String) {
        val cli = clienteRepository.buscarPorId(clienteId)
        _uiState.update {
            it.copy(
                clienteSeleccionadoId = clienteId,
                direccionEntrega = cli?.direccion ?: it.direccionEntrega,
                masaSeleccionada = cli?.masaFavorita ?: it.masaSeleccionada
            )
        }
    }

    fun seleccionarPizza(pizzaId: Int) = _uiState.update { it.copy(pizzaSeleccionadaId = pizzaId) }
    fun seleccionarTamano(t: TamanoPizza) = _uiState.update { it.copy(tamanoSeleccionado = t) }
    fun seleccionarMasa(m: TipoMasaFavorita) = _uiState.update { it.copy(masaSeleccionada = m) }
    fun onCantidadChange(v: String) = _uiState.update { it.copy(cantidadTexto = v.filter { c -> c.isDigit() }.take(3)) }
    fun onModalidadEntregaChange(m: ModalidadEntrega) = _uiState.update { it.copy(modalidadEntrega = m) }
    fun onDireccionEntregaChange(v: String) = _uiState.update { it.copy(direccionEntrega = v) }
    fun onPreferenciasEntregaChange(v: String) = _uiState.update { it.copy(preferenciasEntrega = v) }

    fun alternarExtra(extra: String) {
        _uiState.update { actual ->
            val nuevos = if (extra in actual.extrasSeleccionados) {
                actual.extrasSeleccionados - extra
            } else {
                actual.extrasSeleccionados + extra
            }
            actual.copy(extrasSeleccionados = nuevos)
        }
    }

    /** Agrega la pizza actualmente personalizada al carrito con validación de cantidad. */
    fun agregarPersonalizadaAlCarrito() {
        val e = _uiState.value
        val pizza = e.pizzaSeleccionadaId?.let { catalogoRepository.buscarPorId(it) }
            ?: catalogoRepository.obtenerTodos().firstOrNull()
            ?: run {
                _uiState.update { it.copy(mensajeEstado = "No hay pizzas disponibles en el catálogo.", esError = true) }
                return
            }
        Validaciones.validarCantidadTexto(e.cantidadTexto)?.let { msg ->
            _uiState.update { it.copy(mensajeEstado = msg, esError = true) }
            return
        }
        val cant = e.cantidadTexto.toInt()
        val item = ItemPedido(
            pizza = pizza,
            tamano = e.tamanoSeleccionado,
            masa = e.masaSeleccionada,
            ingredientesExtra = e.extrasSeleccionados.toList().sorted(),
            cantidad = cant
        )
        _uiState.update {
            it.copy(
                itemsCarrito = it.itemsCarrito + item,
                extrasSeleccionados = emptySet(),
                cantidadTexto = "1",
                mensajeEstado = "Agregada al carrito: ${item.resumenLinea()}.",
                esError = false
            )
        }
    }

    /** Agregado rápido desde las tarjetas editoriales del Portal Cliente. */
    fun agregarRapidoAlCarrito(pizza: PizzaProducto, tamano: TamanoPizza = TamanoPizza.MEDIANA) {
        val masa = _uiState.value.masaSeleccionada
        val existenteIdx = _uiState.value.itemsCarrito.indexOfFirst {
            it.pizza.id == pizza.id && it.tamano == tamano && it.masa == masa && it.ingredientesExtra.isEmpty()
        }
        _uiState.update { actual ->
            val lista = if (existenteIdx >= 0) {
                actual.itemsCarrito.mapIndexed { idx, item ->
                    if (idx == existenteIdx) item.copy(cantidad = (item.cantidad + 1).coerceAtMost(100)) else item
                }
            } else {
                actual.itemsCarrito + ItemPedido(pizza = pizza, tamano = tamano, masa = masa, cantidad = 1)
            }
            actual.copy(
                itemsCarrito = lista,
                mensajeEstado = "+1 ${pizza.nombre} (${tamano.etiqueta}) añadida a tu orden.",
                esError = false
            )
        }
    }

    fun eliminarItemCarrito(indice: Int) {
        _uiState.update { actual ->
            if (indice !in actual.itemsCarrito.indices) return@update actual
            actual.copy(itemsCarrito = actual.itemsCarrito.filterIndexed { i, _ -> i != indice })
        }
    }

    fun vaciarCarrito() = _uiState.update { it.copy(itemsCarrito = emptyList(), ultimoPedidoConfirmado = null) }

    fun confirmarPedidoDesdeCarrito(
        actor: String = "Personal PizzeriaApp",
        onCreado: (Pedido) -> Unit = {}
    ) {
        viewModelScope.launch { ejecutarConfirmarPedido(actor, onCreado) }
    }

    internal suspend fun ejecutarConfirmarPedido(
        actor: String = "Personal PizzeriaApp",
        onCreado: (Pedido) -> Unit = {}
    ): Pedido? {
        val e = _uiState.value
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Verificando inventario y registrando pedido...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val cliente = e.clienteSeleccionadoId?.let { clienteRepository.buscarPorId(it) }
                ?: e.clienteCorreoRestriccion?.let { clienteRepository.buscarPorCorreo(it) }
                ?: clienteRepository.obtenerTodos().firstOrNull()
                ?: throw PizzeriaException.EntidadNoEncontradaException("Cliente", "Selecciona un cliente antes de confirmar.")

            val itemsFinales = e.itemsCarrito.ifEmpty {
                val pizza = e.pizzaSeleccionadaId?.let { catalogoRepository.buscarPorId(it) }
                    ?: throw PizzeriaException.ValidacionException("items", "Agrega al menos una pizza al pedido.")
                val cant = e.cantidadTexto.toIntOrNull()
                    ?: throw PizzeriaException.ValidacionException("cantidad", "Ingresa una cantidad válida (1 a 100).")
                listOf(
                    ItemPedido(
                        pizza = pizza,
                        tamano = e.tamanoSeleccionado,
                        masa = e.masaSeleccionada,
                        ingredientesExtra = e.extrasSeleccionados.toList().sorted(),
                        cantidad = cant
                    )
                )
            }

            val creado = pedidoRepository.crearPedido(
                cliente = cliente,
                items = itemsFinales,
                modalidadEntrega = e.modalidadEntrega,
                direccionEntrega = e.direccionEntrega.ifBlank { cliente.direccion },
                preferenciasEntrega = e.preferenciasEntrega,
                actor = actor
            )
            _uiState.update {
                it.copy(
                    itemsCarrito = emptyList(),
                    extrasSeleccionados = emptySet(),
                    cantidadTexto = "1",
                    preferenciasEntrega = "",
                    ultimoPedidoConfirmado = creado,
                    mensajeEstado = "¡Pedido #${creado.codigoCorto} registrado! Notificación enviada al cliente.",
                    esError = false
                )
            }
            onCreado(creado)
            creado
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } catch (ex: Exception) {
            _uiState.update { it.copy(mensajeEstado = "Error al crear pedido: ${ex.message}", esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    // --- Seguimiento, Actualización, Repartidores, Fusión y Eliminación ---
    fun avanzarEstado(pedidoId: String, actor: String = "Personal PizzeriaApp", onActualizado: (Pedido) -> Unit = {}) {
        viewModelScope.launch { ejecutarAvanzarEstado(pedidoId, actor, onActualizado) }
    }

    internal suspend fun ejecutarAvanzarEstado(
        pedidoId: String,
        actor: String = "Personal PizzeriaApp",
        onActualizado: (Pedido) -> Unit = {}
    ): Pedido? {
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Actualizando estado y notificando...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val act = pedidoRepository.avanzarEstado(pedidoId, actor)
            val extraMsg = if (act.estado == EstadoPedido.EN_CAMINO) {
                " Recordatorio automático de entrega programado."
            } else ""
            _uiState.update {
                it.copy(
                    mensajeEstado = "Pedido #${act.codigoCorto} avanzado a '${act.estado.etiqueta}'.$extraMsg",
                    esError = false
                )
            }
            onActualizado(act)
            act
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun asignarRepartidor(pedidoId: String, repartidorId: String? = null, onActualizado: (Pedido) -> Unit = {}) {
        viewModelScope.launch { ejecutarAsignarRepartidor(pedidoId, repartidorId, onActualizado) }
    }

    internal suspend fun ejecutarAsignarRepartidor(
        pedidoId: String,
        repartidorId: String? = null,
        onActualizado: (Pedido) -> Unit = {}
    ): Pedido? {
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Coordinando repartidor...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val act = pedidoRepository.asignarRepartidor(pedidoId, repartidorId)
            _uiState.update {
                it.copy(
                    mensajeEstado = "Repartidor ${act.repartidor?.nombre} asignado al pedido #${act.codigoCorto}.",
                    esError = false
                )
            }
            onActualizado(act)
            act
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun actualizarPreferenciasPedido(
        pedidoId: String,
        modalidad: ModalidadEntrega,
        direccion: String,
        preferencias: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeCarga = "Actualizando detalles del pedido...", mensajeEstado = "", esError = false) }
            try {
                if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
                val act = pedidoRepository.actualizarDetalles(pedidoId, modalidad, direccion, preferencias)
                _uiState.update { it.copy(mensajeEstado = "Detalles del pedido #${act.codigoCorto} actualizados.", esError = false) }
            } catch (ex: PizzeriaException) {
                _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            } finally {
                _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
            }
        }
    }

    fun cancelarPedido(pedidoId: String, motivo: String = "Cancelado desde gestión operativa", onActualizado: (Pedido) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeCarga = "Cancelando pedido...", mensajeEstado = "", esError = false) }
            try {
                if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
                val act = pedidoRepository.cancelarPedido(pedidoId, motivo)
                _uiState.update { it.copy(mensajeEstado = "Pedido #${act.codigoCorto} cancelado.", esError = false) }
                onActualizado(act)
            } catch (ex: PizzeriaException) {
                _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            } finally {
                _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
            }
        }
    }

    fun eliminarPedido(pedidoId: String) {
        viewModelScope.launch { ejecutarEliminarPedido(pedidoId) }
    }

    internal suspend fun ejecutarEliminarPedido(pedidoId: String): Boolean {
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Eliminando pedido...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            pedidoRepository.eliminarPedido(pedidoId)
            _uiState.update { it.copy(mensajeEstado = "Pedido eliminado permanentemente.", esError = false) }
            true
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            false
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    /** Fusiona dos pedidos activos del mismo cliente usando el operador `+` de `Pedido`. */
    fun fusionarConOtroPedidoActivo(pedidoId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeCarga = "Fusionando pedidos con operador '+'...", mensajeEstado = "", esError = false) }
            try {
                if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
                val base = pedidoRepository.buscarPorId(pedidoId)
                    ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "Pedido no encontrado.")
                val pareja = pedidoRepository.obtenerTodos().firstOrNull {
                    it.id != base.id && it.cliente == base.cliente && it.estado.esActivo
                } ?: throw PizzeriaException.ValidacionException(
                    "fusion",
                    "${base.cliente.nombre} necesita al menos otro pedido activo para fusionar."
                )
                val combinado = pedidoRepository.fusionarPedidos(base.id, pareja.id)
                _uiState.update {
                    it.copy(
                        mensajeEstado = "Pedidos fusionados en #${combinado.codigoCorto} (${combinado.cantidadTotalPizzas} unidades).",
                        esError = false
                    )
                }
            } catch (ex: PizzeriaException) {
                _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            } finally {
                _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
            }
        }
    }

    fun limpiarMensaje() = _uiState.update { it.copy(mensajeEstado = "", esError = false) }

    override fun onCleared() {
        super.onCleared()
        flujoScope.cancel()
    }
}
