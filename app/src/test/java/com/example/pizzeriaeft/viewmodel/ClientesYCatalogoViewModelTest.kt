package com.example.pizzeriaeft.viewmodel

import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.EstadoRepartidor
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.OrdenCliente
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de [ClientesViewModel] y [CatalogoLogisticaViewModel] inyectando
 * repositorios falsos (DIP). Valida CRUD completo, prevención de duplicados, filtros reactivos,
 * reposición de inventario y gestión de repartidores.
 */
class ClientesYCatalogoViewModelTest {

    private lateinit var clienteRepo: FakeClienteRepository
    private lateinit var catalogoRepo: FakeCatalogoRepository
    private lateinit var repartidorRepo: FakeRepartidorRepository
    private lateinit var clientesVm: ClientesViewModel
    private lateinit var catalogoVm: CatalogoLogisticaViewModel

    @Before
    fun configurar() {
        clienteRepo = FakeClienteRepository()
        catalogoRepo = FakeCatalogoRepository()
        repartidorRepo = FakeRepartidorRepository()
        clientesVm = ClientesViewModel(clienteRepo, demoraSimuladaMs = 0L)
        catalogoVm = CatalogoLogisticaViewModel(catalogoRepo, repartidorRepo, demoraSimuladaMs = 0L)
    }

    @Test
    fun clientesCrud_crearEditarRechazarDuplicadoYEliminar() = runBlocking {
        // 1. Crear nuevo cliente válido
        clientesVm.abrirFormularioNuevo()
        clientesVm.onNombreChange("Matías Paredes")
        clientesVm.onTelefonoChange("+56 9 4321 8765")
        clientesVm.onCorreoChange("matias@pizzeria.cl")
        clientesVm.onDireccionChange("Av. Ossa 1450, La Reina")
        clientesVm.onMasaFavoritaChange(TipoMasaFavorita.INTEGRAL_GRANO)
        clientesVm.onCategoriaFormChange(CategoriaCliente.FRECUENTE)

        assertTrue(clientesVm.uiState.value.formularioValido)
        val creado = clientesVm.ejecutarGuardarCliente()
        assertNotNull(creado)
        assertEquals(3, clientesVm.todosLosClientes.value.size)
        assertFalse(clientesVm.uiState.value.esError)

        // 2. Rechazar duplicado por correo
        clientesVm.abrirFormularioNuevo()
        clientesVm.onNombreChange("Otro Matías")
        clientesVm.onTelefonoChange("+56 9 4321 0000")
        clientesVm.onCorreoChange("matias@pizzeria.cl")
        clientesVm.onDireccionChange("Calle Uno 123")
        val duplicado = clientesVm.ejecutarGuardarCliente()
        assertNull(duplicado)
        assertTrue(clientesVm.uiState.value.esError)

        // 3. Editar cliente existente
        clientesVm.cargarParaEdicion(creado!!)
        clientesVm.onNombreChange("Matías Paredes VIP")
        clientesVm.onCategoriaFormChange(CategoriaCliente.VIP)
        val editado = clientesVm.ejecutarGuardarCliente()
        assertNotNull(editado)
        assertEquals("Matías Paredes VIP", editado?.nombre)
        assertEquals(CategoriaCliente.VIP, editado?.categoria)

        // 4. Eliminar cliente
        assertTrue(clientesVm.ejecutarEliminarCliente(creado.id))
        assertEquals(2, clientesVm.todosLosClientes.value.size)
    }

    @Test
    fun clientesFiltros_filtraPorCategoriaYOrdenaPorHistorial() {
        clientesVm.onCategoriaFiltroChange(CategoriaCliente.VIP)
        assertEquals(1, clientesVm.clientesFiltrados.value.size)
        assertEquals("Carolina Delgado", clientesVm.clientesFiltrados.value.first().nombre)

        clientesVm.onCategoriaFiltroChange(null)
        clientesVm.onOrdenChange(OrdenCliente.MAS_PEDIDOS)
        assertEquals("Carolina Delgado", clientesVm.clientesFiltrados.value.first().nombre)
    }

    @Test
    fun catalogoPizzasCrud_creaEditaFiltraPromosYElimina() = runBlocking {
        catalogoVm.abrirFormularioNuevaPizza()
        catalogoVm.onPizzaNombreChange("Diavola Picante")
        catalogoVm.onPizzaSubtituloChange("Pepperoni y miel")
        catalogoVm.onPizzaDescripcionChange("Horneada a 480 grados")
        catalogoVm.onPizzaPrecioChange("14990")
        catalogoVm.onPizzaIngredientesChange("Masa Madre, Mozzarella, Pepperoni")
        catalogoVm.onPizzaCategoriaChange(CategoriaPizza.ESPECIALES)
        catalogoVm.onPizzaDescuentoChange("15")

        assertTrue(catalogoVm.uiState.value.formularioPizzaValido)
        val creada = catalogoVm.ejecutarGuardarPizza()
        assertNotNull(creada)
        assertEquals(15, creada?.descuentoEspecialPorcentaje)

        // Filtro de promocionables (@Promocionable)
        catalogoVm.onSoloPromosChange(true)
        assertTrue(catalogoVm.pizzasFiltradas.value.any { it.id == creada?.id })
        assertTrue(catalogoVm.pizzasFiltradas.value.none { it.nombre == "Quattro Formaggi" })

        // Eliminar producto
        assertTrue(catalogoVm.ejecutarEliminarPizza(creada!!.id))
        assertNull(catalogoRepo.buscarPorId(creada.id))
    }

    @Test
    fun inventario_reponerInsumoEliminaAlertaDeStockCritico() {
        val mozzarellaAntes = catalogoVm.inventario.value.first { it.nombre == "Mozzarella" }
        assertTrue(mozzarellaAntes.requiereReposicion)

        catalogoVm.reponerInsumo("Mozzarella", 10)
        val mozzarellaDespues = catalogoVm.inventario.value.first { it.nombre == "Mozzarella" }
        assertEquals(14, mozzarellaDespues.cantidad)
        assertFalse(mozzarellaDespues.requiereReposicion)
        assertFalse(catalogoVm.uiState.value.esError)
    }

    @Test
    fun repartidores_creaCambiaEstadoYEliminaDeFlota() = runBlocking {
        catalogoVm.toggleFormularioRepartidor(true)
        catalogoVm.onRepNombreChange("Camila Vega")
        catalogoVm.onRepTelefonoChange("+56 9 6111 2222")
        catalogoVm.onRepZonaChange("Las Condes")
        catalogoVm.onRepDistanciaChange("2.1")
        catalogoVm.onRepVehiculoChange("Moto térmica")

        assertTrue(catalogoVm.uiState.value.formularioRepValido)
        val nueva = catalogoVm.ejecutarCrearRepartidor()
        assertNotNull(nueva)
        assertEquals(3, catalogoVm.repartidores.value.size)

        catalogoVm.cambiarEstadoRepartidor(nueva!!.id, EstadoRepartidor.EN_RUTA)
        assertEquals(EstadoRepartidor.EN_RUTA, repartidorRepo.buscarPorId(nueva.id)?.estado)

        catalogoVm.eliminarRepartidor(nueva.id)
        assertEquals(2, catalogoVm.repartidores.value.size)
    }
}
