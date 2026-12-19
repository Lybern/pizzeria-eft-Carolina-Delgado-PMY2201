package com.example.pizzeriaeft

import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.EstadoRepartidor
import com.example.pizzeriaeft.model.ItemPedido
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.TamanoPizza
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.CatalogoRepositoryLocal
import com.example.pizzeriaeft.repository.ClienteRepositoryLocal
import com.example.pizzeriaeft.repository.NotificacionRepositoryLocal
import com.example.pizzeriaeft.repository.OrdenCatalogo
import com.example.pizzeriaeft.repository.OrdenCliente
import com.example.pizzeriaeft.repository.OrdenPedido
import com.example.pizzeriaeft.repository.PedidoRepositoryLocal
import com.example.pizzeriaeft.repository.RepartidorRepositoryLocal
import com.example.pizzeriaeft.util.PizzeriaException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias integrales de CRUD, filtros, ordenamiento, inventario,
 * asignación de repartidores y máquina de estados en los repositorios locales.
 */
class RepositoriosCrudYLogisticaTest {

    @Before
    fun setUp() {
        ClienteRepositoryLocal.reiniciarDatosBase()
        CatalogoRepositoryLocal.reiniciarDatosBase()
        RepartidorRepositoryLocal.reiniciarDatosBase()
        NotificacionRepositoryLocal.reiniciarDatosBase()
        PedidoRepositoryLocal.reiniciarDatosBase()
    }

    @Test
    fun clienteCrudYFiltros_crearActualizarFiltrarYEliminar() {
        val creado = ClienteRepositoryLocal.crear(
            nombre = "Elena Vargas",
            telefono = "981112233",
            correo = "elena.vargas@correo.cl",
            direccion = "Av. Bilbao 2100",
            preferenciasCompra = "Extra queso",
            masaFavorita = TipoMasaFavorita.MASA_MADRE,
            categoria = CategoriaCliente.VIP
        )
        assertEquals("+56 (9) 8111-2233", creado.telefono)

        val actualizado = ClienteRepositoryLocal.actualizar(
            id = creado.id,
            nombre = "Elena Vargas Soto",
            telefono = "981112233",
            correo = "elena.vargas@correo.cl",
            direccion = "Av. Bilbao 2250",
            preferenciasCompra = "Sin cebolla",
            masaFavorita = TipoMasaFavorita.INTEGRAL_GRANO,
            categoria = CategoriaCliente.VIP
        )
        assertEquals("Elena Vargas Soto", actualizado.nombre)

        val filtrados = ClienteRepositoryLocal.filtrarYOrdenar(
            consulta = "Elena",
            categoria = CategoriaCliente.VIP,
            orden = OrdenCliente.NOMBRE_ASC
        )
        assertEquals(1, filtrados.size)

        assertTrue(ClienteRepositoryLocal.eliminar(creado.id))
        assertNull(ClienteRepositoryLocal.buscarPorId(creado.id))
    }

    @Test
    fun catalogoCrudEInventario_controlaStockYRechazaAgotado() {
        val pizza = CatalogoRepositoryLocal.crearProducto(
            nombre = "Pizza Carbonara",
            subtitulo = "Guanciale y Pecorino",
            descripcion = "Crema suave con pimienta negra.",
            precioBase = 14_990,
            ingredientes = listOf("Masa Madre", "Fior di Latte", "Trufa Negra"),
            categoria = CategoriaPizza.BIANCHE,
            descuentoEspecialPorcentaje = 10
        )
        val ordenadas = CatalogoRepositoryLocal.filtrarYOrdenar(
            categoria = CategoriaPizza.BIANCHE,
            orden = OrdenCatalogo.PRECIO_ASC
        )
        assertTrue(ordenadas.any { it.id == pizza.id })

        // Trufa Negra comienza con stock 4; pedir 5 unidades debe lanzar StockInsuficienteException
        var sinStock = false
        try {
            CatalogoRepositoryLocal.verificarYDescontarStock(List(5) { "Trufa Negra" })
        } catch (e: PizzeriaException.StockInsuficienteException) {
            sinStock = e.faltantes["Trufa Negra"] == 1
        }
        assertTrue(sinStock)

        val repuesto = CatalogoRepositoryLocal.reponerInsumo("Trufa Negra", 10)
        assertEquals(14, repuesto.cantidad)

        assertTrue(CatalogoRepositoryLocal.eliminarProducto(pizza.id))
    }

    @Test
    fun flujoPedidoYRepartidores_asignaMasCercanoAvanzaYLibera() {
        val cliente = ClienteRepositoryLocal.obtenerTodos().first()
        val margherita = CatalogoRepositoryLocal.buscarPorId(1)!!

        val pedido = PedidoRepositoryLocal.crearPedido(
            cliente = cliente,
            items = listOf(ItemPedido(pizza = margherita, tamano = TamanoPizza.MEDIANA, cantidad = 1)),
            modalidadEntrega = ModalidadEntrega.EXPRESS,
            direccionEntrega = cliente.direccion,
            preferenciasEntrega = "Dejar en recepción"
        )
        assertEquals(EstadoPedido.EN_PREPARACION, pedido.estado)
        assertEquals(1, pedido.historialEventos.size)

        val listo = PedidoRepositoryLocal.avanzarEstado(pedido.id)
        assertEquals(EstadoPedido.LISTO, listo.estado)

        // Al pasar a EN_CAMINO en Express, asigna automáticamente el repartidor disponible más cercano (Carlos Silva, 1.2 km)
        val enCamino = PedidoRepositoryLocal.avanzarEstado(pedido.id)
        assertEquals(EstadoPedido.EN_CAMINO, enCamino.estado)
        assertNotNull(enCamino.repartidor)
        assertEquals("rep-01", enCamino.repartidor!!.id)
        assertEquals(EstadoRepartidor.EN_RUTA, RepartidorRepositoryLocal.buscarPorId("rep-01")!!.estado)

        // Al marcar ENTREGADO, libera al repartidor e incrementa sus entregas
        val entregado = PedidoRepositoryLocal.avanzarEstado(pedido.id)
        assertEquals(EstadoPedido.ENTREGADO, entregado.estado)
        val repFinal = RepartidorRepositoryLocal.buscarPorId("rep-01")!!
        assertEquals(EstadoRepartidor.DISPONIBLE, repFinal.estado)
        assertEquals(15, repFinal.entregasCompletadas)

        // Filtros avanzados y eliminación
        val filtrados = PedidoRepositoryLocal.filtrarYOrdenar(
            estado = EstadoPedido.ENTREGADO,
            modalidad = ModalidadEntrega.EXPRESS,
            orden = OrdenPedido.MAYOR_TOTAL
        )
        assertTrue(filtrados.any { it.id == pedido.id })
        assertTrue(PedidoRepositoryLocal.eliminarPedido(pedido.id))
        assertNull(PedidoRepositoryLocal.buscarPorId(pedido.id))
    }

    @Test
    fun fusionPedidosYNotificacionesAutomaticas_funcionanEnConjunto() {
        val cliente = ClienteRepositoryLocal.obtenerTodos().first()
        val pizza = CatalogoRepositoryLocal.buscarPorId(1)!!

        val p1 = PedidoRepositoryLocal.crearPedido(
            cliente = cliente,
            items = listOf(ItemPedido(pizza = pizza, cantidad = 1)),
            modalidadEntrega = ModalidadEntrega.EXPRESS,
            direccionEntrega = cliente.direccion,
            preferenciasEntrega = "Nota 1"
        )
        val p2 = PedidoRepositoryLocal.crearPedido(
            cliente = cliente,
            items = listOf(ItemPedido(pizza = pizza, cantidad = 1)),
            modalidadEntrega = ModalidadEntrega.EXPRESS,
            direccionEntrega = cliente.direccion,
            preferenciasEntrega = "Nota 2"
        )

        val fusionado = PedidoRepositoryLocal.fusionarPedidos(p1.id, p2.id)
        assertEquals(2, fusionado.cantidadTotalPizzas)
        assertNull(PedidoRepositoryLocal.buscarPorId(p1.id))
        assertNull(PedidoRepositoryLocal.buscarPorId(p2.id))

        val promo = NotificacionRepositoryLocal.emitirPromocionAutomatica(cliente)
        assertNotNull(promo)
    }
}
