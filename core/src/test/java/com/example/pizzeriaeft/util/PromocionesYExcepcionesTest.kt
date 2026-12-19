package com.example.pizzeriaeft.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas unitarias para [Promociones] y la jerarquía [PizzeriaException].
 */
class PromocionesYExcepcionesTest {

    @Test
    fun estaEnTemporada_evaluaCorrectamenteRangoFechas() {
        assertTrue(Promociones.estaEnTemporada(LocalDate.now()))
        assertFalse(Promociones.estaEnTemporada(LocalDate.now().plusMonths(3)))
    }

    @Test
    fun evaluarMensajePromocionAutomatica_activaAlertasSegunCondicion() {
        val msgFrecuente = Promociones.evaluarMensajePromocionAutomatica(
            fecha = LocalDate.now().plusMonths(3),
            pedidosPreviosCliente = 2
        )
        assertNotNull(msgFrecuente)
        assertTrue(msgFrecuente!!.contains("Frecuente"))

        val msgTemporada = Promociones.evaluarMensajePromocionAutomatica(
            fecha = LocalDate.now(),
            pedidosPreviosCliente = 0
        )
        assertNotNull(msgTemporada)
        assertTrue(msgTemporada!!.contains("15%"))

        val sinPromo = Promociones.evaluarMensajePromocionAutomatica(
            fecha = LocalDate.now().plusMonths(3),
            pedidosPreviosCliente = 0
        )
        assertNull(sinPromo)
    }

    @Test
    fun jerarquiaExcepciones_conservaMensajeYMetadatos() {
        val stockEx: PizzeriaException = PizzeriaException.StockInsuficienteException(
            faltantes = mapOf("Pepperoni" to 2),
            mensaje = "Falta pepperoni en bodega."
        )
        assertTrue(stockEx is PizzeriaException.StockInsuficienteException)
        val especifica = stockEx as PizzeriaException.StockInsuficienteException
        assertTrue(especifica.faltantes["Pepperoni"] == 2)
        assertTrue(stockEx.mensajeUsuario.contains("pepperoni", ignoreCase = true))
    }
}
