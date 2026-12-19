package com.example.pizzeriaeft.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias para [Seguridad] y funciones de formato monetario [clp].
 */
class SeguridadYFormatoTest {

    @Test
    fun hashContrasenia_generaSaltUnicoYVerificaCorrectamente() {
        val hash1 = Seguridad.hashContrasenia("Admin1234")
        val hash2 = Seguridad.hashContrasenia("Admin1234")

        assertTrue(hash1.contains(":"))
        assertNotEquals(hash1, hash2) // Salt aleatorio distinto en cada ejecución
        assertTrue(Seguridad.verificarContrasenia("Admin1234", hash1))
        assertTrue(Seguridad.verificarContrasenia("Admin1234", hash2))
        assertFalse(Seguridad.verificarContrasenia("Incorrecta9", hash1))
        assertFalse(Seguridad.verificarContrasenia("", hash1))
    }

    @Test
    fun generarCodigoRecuperacion_produceSeisDigitosYEnmascaraCorreo() {
        val otp = Seguridad.generarCodigoRecuperacion()
        assertEquals(6, otp.length)
        assertTrue(otp.all { it.isDigit() })
        assertEquals("ca***@pizzeria.cl", Seguridad.enmascararCorreo("carolina@pizzeria.cl"))
    }

    @Test
    fun evaluarFortaleza_clasificaCorrectamenteCadaNivel() {
        assertEquals(NivelSeguridadContrasenia.VACIA, Seguridad.evaluarFortaleza(""))
        assertEquals(NivelSeguridadContrasenia.DEBIL, Seguridad.evaluarFortaleza("abc"))
        assertEquals(NivelSeguridadContrasenia.MEDIA, Seguridad.evaluarFortaleza("pizza1"))
        assertEquals(NivelSeguridadContrasenia.ALTA, Seguridad.evaluarFortaleza("Pizza12"))
        assertEquals(NivelSeguridadContrasenia.OPTIMA, Seguridad.evaluarFortaleza("Pizza@2026!"))
    }

    @Test
    fun formatoClp_formateaEnterosYDecimalesConSeparadorChileno() {
        assertEquals("$ 12.990", 12990.clp())
        assertEquals("$ 15.490", 15490.4.clp())
        assertEquals("$ 0", 0.clp())
    }
}
