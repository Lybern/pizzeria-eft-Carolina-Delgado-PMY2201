package com.example.pizzeriaeft

import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.ComboFamiliar
import com.example.pizzeriaeft.model.ItemPedido
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.PizzaPromocional
import com.example.pizzeriaeft.model.TamanoPizza
import com.example.pizzeriaeft.model.esPromocionable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas unitarias de reglas del dominio: `@Promocionable`, descuentos, IVA,
 * sobrecarga de operadores (`+`, `==`), desestructuración e igualdad (`equals`/`hashCode`).
 */
class DominioYCalculosTest {

    private val clienteDemo = Cliente(
        id = "cli-t1",
        nombre = "Carolina Delgado",
        telefono = "+56 (9) 8765-4321",
        correo = "carolina@pizzeria.cl",
        direccion = "Av. Providencia 1420"
    )

    private val pizzaPromo = PizzaPromocional(
        id = 1,
        nombre = "Margherita di Bufala",
        subtitulo = "D.O.P.",
        descripcion = "Clásica",
        precioBase = 10_000,
        ingredientes = listOf("Masa Madre", "Pomodoro", "Mozzarella")
    )

    private val combo = ComboFamiliar(
        id = 2,
        nombre = "Combo Familiar",
        subtitulo = "2 Pizzas",
        descripcion = "Familiar",
        precioBase = 20_000,
        ingredientes = listOf("Masa Madre", "Pomodoro", "Pepperoni")
    )

    @Test
    fun anotacionPromocionable_detectaDescuentosCorrectamente() {
        assertTrue(pizzaPromo.esPromocionable())
        assertEquals(10, pizzaPromo.porcentajePromocionEfectivo())
        assertTrue(combo.esPromocionable())
        assertEquals(15, combo.porcentajePromocionEfectivo())

        val normal = PizzaProducto(
            id = 3,
            nombre = "Fugazzeta",
            subtitulo = "Clásica",
            descripcion = "Cebolla",
            precioBase = 11_000,
            ingredientes = listOf("Masa Madre", "Cebolla"),
            categoria = CategoriaPizza.BIANCHE
        )
        assertFalse(normal.esPromocionable())
        assertEquals(0, normal.porcentajePromocionEfectivo())
    }

    @Test
    fun calculoEconomicoPedido_aplicaDescuentosVolumenTemporadaEIva() {
        val pedido = Pedido(
            cliente = clienteDemo,
            items = listOf(
                ItemPedido(pizza = pizzaPromo, tamano = TamanoPizza.MEDIANA, cantidad = 4)
            ),
            modalidadEntrega = ModalidadEntrega.RETIRO_HORNO,
            fecha = LocalDate.now()
        )
        assertEquals(40_000, pedido.subtotalItems)
        assertTrue(pedido.descuentoTemporada > 0)
        assertTrue(pedido.descuentoPromocionable > 0)
        assertTrue(pedido.descuentoVolumen > 0)
        assertEquals(0, pedido.costoEnvio)
        assertEquals(pedido.baseImponible + pedido.iva, pedido.total)
    }

    @Test
    fun sobrecargaOperadorPlus_combinaPedidosDelMismoCliente() {
        val p1 = Pedido(
            cliente = clienteDemo,
            items = listOf(ItemPedido(pizza = pizzaPromo, cantidad = 1)),
            preferenciasEntrega = "Sin picante"
        )
        val p2 = Pedido(
            cliente = clienteDemo,
            items = listOf(ItemPedido(pizza = combo, cantidad = 1)),
            preferenciasEntrega = "Extra servilletas"
        )
        val fusion = p1 + p2
        assertEquals(2, fusion.cantidadTotalPizzas)
        assertEquals("Sin picante | Extra servilletas", fusion.preferenciasEntrega)
        assertTrue(fusion.historialEventos.any { it.descripcion.contains("fusionados") })
    }

    @Test
    fun desestructuracionEIgualdad_previeneDuplicadosEnSet() {
        val (nombre, correo, telefono, direccion) = clienteDemo
        assertEquals("Carolina Delgado", nombre)
        assertEquals("carolina@pizzeria.cl", correo)
        assertEquals("+56 (9) 8765-4321", telefono)
        assertEquals("Av. Providencia 1420", direccion)

        val clienteDuplicado = Cliente(
            id = "cli-otro",
            nombre = "Otro Nombre",
            telefono = "+56 (9) 1111-1111",
            correo = "CAROLINA@PIZZERIA.CL",
            direccion = "Otra Dirección"
        )
        assertEquals(clienteDemo, clienteDuplicado)
        val conjunto = mutableSetOf(clienteDemo)
        assertFalse(conjunto.add(clienteDuplicado))
        assertEquals(1, conjunto.size)
    }
}
