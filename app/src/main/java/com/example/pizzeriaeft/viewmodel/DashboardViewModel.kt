package com.example.pizzeriaeft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.InsumoInventario
import com.example.pizzeriaeft.model.NotificacionApp
import com.example.pizzeriaeft.model.ResumenPizzeria
import com.example.pizzeriaeft.repository.CatalogoRepository
import com.example.pizzeriaeft.repository.ClienteRepository
import com.example.pizzeriaeft.repository.NotificacionRepository
import com.example.pizzeriaeft.repository.PedidoRepository
import com.example.pizzeriaeft.repository.RepartidorRepository
import com.example.pizzeriaeft.util.clp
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado transitorio de feedback y progreso del panel principal.
 */
data class DashboardEstadoUi(
    val cargando: Boolean = false,
    val mensajeCarga: String = "",
    val mensajeEstado: String = "",
    val esError: Boolean = false
)

/**
 * ViewModel del Panel Operativo Principal (SRP + DIP).
 * Combina en tiempo real los flujos `StateFlow` de clientes, pedidos, repartidores e inventario
 * sin necesidad de recargas manuales.
 */
class DashboardViewModel(
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository,
    private val repartidorRepository: RepartidorRepository,
    private val catalogoRepository: CatalogoRepository,
    private val notificacionRepository: NotificacionRepository,
    private val demoraSimuladaMs: Long = 450L,
    flowDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) : ViewModel() {

    private val flujoScope = CoroutineScope(SupervisorJob() + flowDispatcher)

    private val _estadoUi = MutableStateFlow(DashboardEstadoUi())
    val estadoUi: StateFlow<DashboardEstadoUi> = _estadoUi.asStateFlow()

    val resumen: StateFlow<ResumenPizzeria> = combine(
        clienteRepository.clientes,
        pedidoRepository.pedidos,
        repartidorRepository.repartidores,
        catalogoRepository.inventario
    ) { clientes, pedidos, repartidores, inventario ->
        ResumenPizzeria(
            totalClientes = clientes.size,
            clientesVip = clientes.count { it.categoria == CategoriaCliente.VIP },
            totalPedidos = pedidos.size,
            pedidosEnPreparacion = pedidos.count { it.estado == EstadoPedido.EN_PREPARACION || it.estado == EstadoPedido.LISTO },
            pedidosEnCamino = pedidos.count { it.estado == EstadoPedido.EN_CAMINO },
            pedidosEntregados = pedidos.count { it.estado == EstadoPedido.ENTREGADO },
            repartidoresDisponibles = repartidores.count { it.disponible },
            totalRepartidores = repartidores.size,
            ventasTotales = pedidos.filter { it.estado != EstadoPedido.CANCELADO }.sumOf { it.total },
            insumosEnAlerta = inventario.count { it.requiereReposicion },
            ultimoClienteNombre = clientes.maxByOrNull { it.fechaRegistroEpochMs }?.nombre ?: "Sin registros",
            ultimoPedidoCodigo = pedidos.firstOrNull()?.codigoCorto ?: "—"
        )
    }.stateIn(flujoScope, SharingStarted.Eagerly, ResumenPizzeria())

    val insumosCriticos: StateFlow<List<InsumoInventario>> = catalogoRepository.inventario
        .map { lista -> lista.filter { it.requiereReposicion } }
        .stateIn(flujoScope, SharingStarted.Eagerly, emptyList())

    val notificaciones: StateFlow<List<NotificacionApp>> = notificacionRepository.notificaciones

    fun generarResumenActualizado() {
        viewModelScope.launch {
            ejecutarActualizacionResumen()
        }
    }

    internal suspend fun ejecutarActualizacionResumen() {
        _estadoUi.update { it.copy(cargando = true, mensajeCarga = "Consolidando indicadores en tiempo real...", mensajeEstado = "", esError = false) }
        try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val r = resumen.value
            _estadoUi.update {
                it.copy(
                    mensajeEstado = "Resumen actualizado: ${r.totalPedidos} pedidos, ${r.totalClientes} clientes y ${r.ventasTotales.clp()} en ventas.",
                    esError = false
                )
            }
        } catch (e: Exception) {
            _estadoUi.update { it.copy(mensajeEstado = "Error al consolidar métricas: ${e.message}", esError = true) }
        } finally {
            _estadoUi.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun emitirPromocionAutomatica(onPublicada: (titulo: String, mensaje: String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            ejecutarEmisionPromocion(onPublicada)
        }
    }

    internal suspend fun ejecutarEmisionPromocion(
        onPublicada: (titulo: String, mensaje: String) -> Unit = { _, _ -> }
    ): NotificacionApp? {
        _estadoUi.update { it.copy(cargando = true, mensajeCarga = "Evaluando condiciones promocionales...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val notif = notificacionRepository.emitirPromocionAutomatica(cliente = null)
            if (notif != null) {
                _estadoUi.update { it.copy(mensajeEstado = "Alerta automática difundida: ${notif.titulo}.", esError = false) }
                onPublicada(notif.titulo, notif.mensaje)
            } else {
                _estadoUi.update { it.copy(mensajeEstado = "No hay campaña promocional vigente en la fecha actual.", esError = true) }
            }
            notif
        } catch (e: Exception) {
            _estadoUi.update { it.copy(mensajeEstado = "No se pudo emitir la promoción: ${e.message}", esError = true) }
            null
        } finally {
            _estadoUi.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun marcarNotificacionLeida(id: String) = notificacionRepository.marcarLeida(id)
    fun marcarTodasLeidas(correo: String? = null) = notificacionRepository.marcarTodasLeidas(correo)
    fun eliminarNotificacion(id: String) = notificacionRepository.eliminar(id)
    fun limpiarMensaje() = _estadoUi.update { it.copy(mensajeEstado = "", esError = false) }

    override fun onCleared() {
        super.onCleared()
        flujoScope.cancel()
    }
}
