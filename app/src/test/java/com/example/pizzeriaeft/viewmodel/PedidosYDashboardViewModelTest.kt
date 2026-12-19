package com.example.pizzeriaeft.viewmodel

import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.EstadoRepartidor
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.TamanoPizza
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.OrdenPedido
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de [PedidosViewModel] y [DashboardViewModel] usando [FakeAppContainer] (DIP).
 * Valida personalización con extras, carrito, descuento de inventario, máquina de estados,
 * asignación y liberación de repartidor, filtros avanzados, KPIs reactivos y alertas promocionales.
 */
class PedidosYDashboardViewModelTest {

    private lateinit var container: FakeAppContainer
    private lateinit var pedidosVm: PedidosViewModel
    private lateinit var dashboardVm: DashboardViewModel

    @Before
    fun configurar() {
        container = FakeAppContainer(emitirPromo = true)
        pedidosVm = PedidosViewModel(
            pedidoRepository = container.pedidoRepository,
            clienteRepository = container.clienteRepository,
            catalogoRepository = container.catalogoRepository,
            repartidorRepository = container.repartidorRepository,
            demoraSimuladaMs = 0L
        )
        dashboardVm = DashboardViewModel(
            clienteRepository = container.clienteRepository,
            pedidoRepository = container.pedidoRepository,
            repartidorRepository = container.repartidorRepository,
            catalogoRepository = container.catalogoRepository,
            notificacionRepository = container.notificacionRepository,
            demoraSimuladaMs = 0L
        )
    }

    @Test
    fun personalizadorYCarrito_creaPedidoDescuentaStockYActualizaDashboard() = runBlocking {
        val stockMozzarellaInicial = container.catalogoRepository.inventario.value
            .first { it.nombre == "Mozzarella" }.cantidad

        pedidosVm.seleccionarCliente("cli-1")
        pedidosVm.seleccionarPizza(1)
        pedidosVm.seleccionarTamano(TamanoPizza.FAMILIAR)
        pedidosVm.seleccionarMasa(TipoMasaFavorita.BORDE_ALVEOLAR)
        pedidosVm.alternarExtra("Pepperoni")
        pedidosVm.onCantidadChange("2")
        pedidosVm.agregarPersonalizadaAlCarrito()

        assertEquals(1, pedidosVm.uiState.value.itemsCarrito.size)
        assertEquals(2, pedidosVm.uiState.value.cantidadTotalCarrito)

        pedidosVm.onModalidadEntregaChange(ModalidadEntrega.EXPRESS)
        pedidosVm.onDireccionEntregaChange("Av. Providencia 1240, Depto 402")
        pedidosVm.onPreferenciasEntregaChange("Tocar timbre 2 veces")

        var callbackPedido: Pedido? = null
        val creado = pedidosVm.ejecutarConfirmarPedido(actor = "Carolina") { callbackPedido = it }

        assertNotNull(creado)
        assertEquals(creado?.id, callbackPedido?.id)
        assertTrue(pedidosVm.uiState.value.itemsCarrito.isEmpty())
        assertEquals(creado?.codigoCorto, pedidosVm.uiState.value.ultimoPedidoConfirmado?.codigoCorto)

        // Verifica descuento real en inventario y actualización reactiva del DashboardViewModel
        val stockMozzarellaFinal = container.catalogoRepository.inventario.value
            .first { it.nombre == "Mozzarella" }.cantidad
        assertEquals(stockMozzarellaInicial - 2, stockMozzarellaFinal)
        assertEquals(1, dashboardVm.resumen.value.totalPedidos)
        assertTrue(dashboardVm.resumen.value.ventasTotales > 0)
    }

    @Test
    fun precargaIntentsYValidaciones_configuraPreferenciasYCodigoDestacado() {
        pedidosVm.precargarDesdeIntent(
            clienteId = "cli-2",
            pizzaId = 2,
            textoExterno = "Sin orégano, entregar en portería"
        )
        assertEquals("cli-2", pedidosVm.uiState.value.clienteSeleccionadoId)
        assertEquals(2, pedidosVm.uiState.value.pizzaSeleccionadaId)
        assertEquals("Sin orégano, entregar en portería", pedidosVm.uiState.value.preferenciasEntrega)

        pedidosVm.onCantidadChange("0")
        assertNotNull(pedidosVm.uiState.value.errorCantidad)

        pedidosVm.aplicarParametrosSeguimiento("EN_CAMINO", "piz101")
        assertEquals(EstadoPedido.EN_CAMINO, pedidosVm.uiState.value.estadoFiltro)
        assertEquals("PIZ101", pedidosVm.uiState.value.codigoDestacado)
    }

    @Test
    fun cicloDeVidaPedido_avanzaEstadosAsignaMasCercanoYLiberaAlEntregar() = runBlocking {
        pedidosVm.seleccionarCliente("cli-1")
        pedidosVm.seleccionarPizza(1)
        pedidosVm.onCantidadChange("1")
        val creado = pedidosVm.ejecutarConfirmarPedido()!!

        // EN_PREPARACION -> LISTO
        val listo = pedidosVm.ejecutarAvanzarEstado(creado.id)
        assertEquals(EstadoPedido.LISTO, listo?.estado)

        // LISTO -> EN_CAMINO (asigna automáticamente el repartidor más cercano: Diego Rojas 1.2 km)
        val enCamino = pedidosVm.ejecutarAvanzarEstado(creado.id)
        assertEquals(EstadoPedido.EN_CAMINO, enCamino?.estado)
        assertEquals("Diego Rojas", enCamino?.repartidor?.nombre)
        assertTrue(pedidosVm.uiState.value.mensajeEstado.contains("Recordatorio automático", ignoreCase = true))
        assertEquals(EstadoRepartidor.EN_RUTA, container.repartidorRepository.buscarPorId("rep-1")?.estado)

        // EN_CAMINO -> ENTREGADO (libera al repartidor y suma 1 entrega)
        val entregado = pedidosVm.ejecutarAvanzarEstado(creado.id)
        assertEquals(EstadoPedido.ENTREGADO, entregado?.estado)
        val diegoFinal = container.repartidorRepository.buscarPorId("rep-1")!!
        assertEquals(EstadoRepartidor.DISPONIBLE, diegoFinal.estado)
        assertEquals(15, diegoFinal.entregasCompletadas)
        assertEquals(1, dashboardVm.resumen.value.pedidosEntregados)
    }

    @Test
    fun filtrosAvanzadosYEliminacion_filtranYOrdenanPedidosCorrectamente() = runBlocking {
        pedidosVm.seleccionarCliente("cli-1")
        pedidosVm.seleccionarPizza(1)
        pedidosVm.onModalidadEntregaChange(ModalidadEntrega.EXPRESS)
        val p1 = pedidosVm.ejecutarConfirmarPedido()!!

        pedidosVm.seleccionarCliente("cli-2")
        pedidosVm.seleccionarPizza(2)
        pedidosVm.onCantidadChange("2")
        pedidosVm.onModalidadEntregaChange(ModalidadEntrega.RETIRO_HORNO)
        val p2 = pedidosVm.ejecutarConfirmarPedido()!!

        pedidosVm.onModalidadFiltroChange(ModalidadEntrega.RETIRO_HORNO)
        assertEquals(1, pedidosVm.pedidosFiltrados.value.size)
        assertEquals(p2.id, pedidosVm.pedidosFiltrados.value.first().id)

        pedidosVm.limpiarFiltros()
        pedidosVm.onOrdenChange(OrdenPedido.MAYOR_TOTAL)
        assertEquals(p2.id, pedidosVm.pedidosFiltrados.value.first().id)

        assertTrue(pedidosVm.ejecutarEliminarPedido(p1.id))
        assertEquals(1, pedidosVm.pedidosFiltrados.value.size)
    }

    @Test
    fun dashboardViewModel_actualizaResumenYEmitePromocionAutomatica() = runBlocking {
        dashboardVm.ejecutarActualizacionResumen()
        assertFalse(dashboardVm.estadoUi.value.esError)
        assertTrue(dashboardVm.estadoUi.value.mensajeEstado.contains("Resumen actualizado"))

        var tituloEmitido = ""
        val notif = dashboardVm.ejecutarEmisionPromocion { titulo, _ -> tituloEmitido = titulo }
        assertNotNull(notif)
        assertEquals(notif?.titulo, tituloEmitido)
        assertEquals(1, dashboardVm.notificaciones.value.size)
        assertEquals(1, dashboardVm.insumosCriticos.value.size)
    }
}
