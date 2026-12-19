package com.example.pizzeriaeft.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias para validaciones Regex y Ranges de [Validaciones].
 */
class ValidacionesTest {

    @Test
    fun validarCorreo_aceptaFormatoValidoYRechazaInvalidos() {
        assertNull(Validaciones.validarCorreo("carolina.delgado@pizzeria.cl"))
        assertNotNull(Validaciones.validarCorreo(""))
        assertNotNull(Validaciones.validarCorreo("sin-arroba.cl"))
        assertNotNull(Validaciones.validarCorreo("usuario@sinextension"))
    }

    @Test
    fun formatearTelefono_normalizaDistintasLongitudes() {
        assertEquals("+56 (9) 8765-4321", Validaciones.formatearTelefono("987654321"))
        assertEquals("+56 (987) 654-321", Validaciones.formatearTelefono("56987654321"))
        assertEquals("+56 (991) 234-5678", Validaciones.formatearTelefono("569912345678"))
        assertNull(Validaciones.formatearTelefono("1234"))
    }

    @Test
    fun validarContraseniaYConfirmacion_exigePoliticaMinima() {
        assertNull(Validaciones.validarContrasenia("Admin1234"))
        assertNotNull(Validaciones.validarContrasenia("12345"))
        assertNotNull(Validaciones.validarContrasenia("sololetras"))
        assertNotNull(Validaciones.validarContrasenia("12345678"))
        assertNull(Validaciones.validarConfirmacionContrasenia("Admin1234", "Admin1234"))
        assertNotNull(Validaciones.validarConfirmacionContrasenia("Admin1234", "Otra1234"))
    }

    @Test
    fun validarRangosNumericos_validaCantidadPrecioYDistancia() {
        assertNull(Validaciones.validarCantidadTexto("1"))
        assertNull(Validaciones.validarCantidadTexto("100"))
        assertNotNull(Validaciones.validarCantidadTexto("0"))
        assertNotNull(Validaciones.validarCantidadTexto("101"))
        assertNotNull(Validaciones.validarCantidadTexto("abc"))

        assertNull(Validaciones.validarPrecioTexto("12990"))
        assertNotNull(Validaciones.validarPrecioTexto("500"))
        assertNotNull(Validaciones.validarPrecioTexto("-1000"))

        assertNull(Validaciones.validarDistanciaKmTexto("2.4"))
        assertNotNull(Validaciones.validarDistanciaKmTexto("0"))
        assertNotNull(Validaciones.validarDistanciaKmTexto("45.0"))
    }

    @Test
    fun validarOtpEIngredientes_validaReglasDominio() {
        assertNull(Validaciones.validarCodigoOtp("482915"))
        assertNotNull(Validaciones.validarCodigoOtp("12345"))
        assertNotNull(Validaciones.validarCodigoOtp("12345A"))

        assertNull(Validaciones.validarIngredientesTexto("Masa Madre, Pomodoro, Mozzarella"))
        assertNotNull(Validaciones.validarIngredientesTexto("SoloMasa"))
    }
}
