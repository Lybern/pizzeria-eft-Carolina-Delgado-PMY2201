package com.example.pizzeriaeft

import com.example.pizzeriaeft.model.RolUsuario
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.AuthRepositoryLocal
import com.example.pizzeriaeft.repository.ClienteRepositoryLocal
import com.example.pizzeriaeft.repository.NotificacionRepositoryLocal
import com.example.pizzeriaeft.util.PizzeriaException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de autenticación segura, bloqueo temporal, registro y recuperación OTP.
 */
class AuthYRecuperacionTest {

    @Before
    fun setUp() {
        ClienteRepositoryLocal.reiniciarDatosBase()
        NotificacionRepositoryLocal.reiniciarDatosBase()
        AuthRepositoryLocal.reiniciarDatosBase()
    }

    @Test
    fun iniciarSesion_credencialesValidasPersonalYCliente() {
        val admin = AuthRepositoryLocal.iniciarSesion("admin@pizzeria.cl", "Admin1234")
        assertEquals(RolUsuario.PERSONAL, admin.rol)
        assertNotNull(AuthRepositoryLocal.sesionActiva.value)

        AuthRepositoryLocal.cerrarSesion()
        assertNull(AuthRepositoryLocal.sesionActiva.value)

        val cliente = AuthRepositoryLocal.iniciarSesion("carolina@pizzeria.cl", "Cliente1234")
        assertEquals(RolUsuario.CLIENTE, cliente.rol)
        assertEquals("cli-001", cliente.clienteId)
    }

    @Test
    fun iniciarSesion_fallosConsecutivosBloqueanTemporalmente() {
        repeat(AuthRepositoryLocal.MAX_INTENTOS_FALLIDOS) {
            var fallo = false
            try {
                AuthRepositoryLocal.iniciarSesion("admin@pizzeria.cl", "ClaveMala9")
            } catch (e: PizzeriaException.AutenticacionException) {
                fallo = true
            }
            assertTrue(fallo)
        }

        var bloqueada = false
        try {
            AuthRepositoryLocal.iniciarSesion("admin@pizzeria.cl", "Admin1234")
        } catch (e: PizzeriaException.AutenticacionException) {
            bloqueada = e.mensajeUsuario.contains("bloqueada", ignoreCase = true)
        }
        assertTrue(bloqueada)
    }

    @Test
    fun recuperacionCompleta_solicitaVerificaYRestableceContrasenia() {
        val solicitud = AuthRepositoryLocal.solicitarRecuperacionContrasenia("carolina@pizzeria.cl")
        assertEquals(6, solicitud.codigoOtp.length)

        // Código incorrecto lanza RecuperacionException
        var codigoIncorrectoFallido = false
        try {
            AuthRepositoryLocal.verificarCodigoRecuperacion("carolina@pizzeria.cl", "000000")
        } catch (e: PizzeriaException.RecuperacionException) {
            codigoIncorrectoFallido = true
        }
        assertTrue(codigoIncorrectoFallido || solicitud.codigoOtp == "000000")

        assertTrue(AuthRepositoryLocal.verificarCodigoRecuperacion("carolina@pizzeria.cl", solicitud.codigoOtp))

        AuthRepositoryLocal.restablecerContrasenia(
            correo = "carolina@pizzeria.cl",
            codigoOtp = solicitud.codigoOtp,
            nuevaContrasenia = "NuevaPizza2026",
            confirmacion = "NuevaPizza2026"
        )

        val cuenta = AuthRepositoryLocal.iniciarSesion("carolina@pizzeria.cl", "NuevaPizza2026")
        assertEquals("carolina@pizzeria.cl", cuenta.correo)

        var claveAntiguaRechazada = false
        try {
            AuthRepositoryLocal.iniciarSesion("carolina@pizzeria.cl", "Cliente1234")
        } catch (_: PizzeriaException.AutenticacionException) {
            claveAntiguaRechazada = true
        }
        assertTrue(claveAntiguaRechazada)
    }

    @Test
    fun registrarCliente_creaCuentaYClienteSinDuplicados() {
        val nuevaCuenta = AuthRepositoryLocal.registrarCliente(
            nombre = "Sofía Méndez",
            correo = "sofia.mendez@correo.cl",
            telefono = "987651234",
            direccion = "Av. Apoquindo 4500",
            contrasenia = "Sofia2026",
            confirmacionContrasenia = "Sofia2026",
            masaFavorita = TipoMasaFavorita.BORDE_ALVEOLAR,
            preferenciasCompra = "Sin aceitunas"
        )
        assertEquals(RolUsuario.CLIENTE, nuevaCuenta.rol)
        assertNotNull(ClienteRepositoryLocal.buscarPorCorreo("sofia.mendez@correo.cl"))

        var duplicada = false
        try {
            AuthRepositoryLocal.registrarCliente(
                nombre = "Sofía Repetida",
                correo = "SOFIA.MENDEZ@CORREO.CL",
                telefono = "987651234",
                direccion = "Otra calle 123",
                contrasenia = "Sofia2026",
                confirmacionContrasenia = "Sofia2026"
            )
        } catch (_: PizzeriaException.EntidadDuplicadaException) {
            duplicada = true
        }
        assertTrue(duplicada)
    }
}
