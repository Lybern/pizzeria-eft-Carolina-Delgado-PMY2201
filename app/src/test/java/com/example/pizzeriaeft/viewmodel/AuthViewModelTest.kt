package com.example.pizzeriaeft.viewmodel

import com.example.pizzeriaeft.model.RolUsuario
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.util.NivelSeguridadContrasenia
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de [AuthViewModel] utilizando [FakeAuthRepository] (DIP).
 * Verifica validaciones en tiempo real, bloqueo por intentos fallidos, registro seguro
 * y el flujo completo de recuperación de contraseña en 3 etapas con OTP.
 */
class AuthViewModelTest {

    private lateinit var authRepo: FakeAuthRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun configurar() {
        authRepo = FakeAuthRepository()
        viewModel = AuthViewModel(authRepository = authRepo, demoraSimuladaMs = 0L)
    }

    @Test
    fun validacionEnTiempoReal_evaluaCorreoYFortalezaContrasenia() {
        viewModel.onCorreoChange("correo-invalido")
        viewModel.onContraseniaChange("abc")
        val estadoInvalido = viewModel.uiState.value
        assertNotNull(estadoInvalido.errorCorreo)
        assertNotNull(estadoInvalido.errorContraseniaRegistro)
        assertEquals(NivelSeguridadContrasenia.DEBIL, estadoInvalido.fortalezaContrasenia)
        assertFalse(estadoInvalido.loginValido)

        viewModel.onCorreoChange("admin@pizzeria.cl")
        viewModel.onContraseniaChange("Segura#2026!")
        val estadoValido = viewModel.uiState.value
        assertNull(estadoValido.errorCorreo)
        assertNull(estadoValido.errorContraseniaRegistro)
        assertTrue(estadoValido.fortalezaContrasenia.ordinal >= NivelSeguridadContrasenia.ALTA.ordinal)
        assertTrue(estadoValido.loginValido)
    }

    @Test
    fun inicioSesionExitoso_actualizaSesionActivaYLimpiaContrasenia() = runBlocking {
        viewModel.rellenarDemoPersonal()
        val cuenta = viewModel.ejecutarInicioSesion()

        assertNotNull(cuenta)
        assertEquals(RolUsuario.PERSONAL, cuenta?.rol)
        assertNotNull(viewModel.sesionActiva.value)
        assertEquals("", viewModel.uiState.value.contrasenia)
        assertFalse(viewModel.uiState.value.esError)
    }

    @Test
    fun intentosFallidosConsecutivos_bloqueanCuentaTemporalmente() = runBlocking {
        viewModel.onCorreoChange("admin@pizzeria.cl")
        viewModel.onContraseniaChange("ClaveMala1")

        repeat(3) {
            val resultado = viewModel.ejecutarInicioSesion()
            assertNull(resultado)
        }

        assertTrue(viewModel.uiState.value.esError)
        assertTrue(viewModel.uiState.value.mensajeEstado.contains("bloqueada", ignoreCase = true))
        assertNull(viewModel.sesionActiva.value)
    }

    @Test
    fun registroCliente_creaCuentaEIniciaSesionAutomaticamente() = runBlocking {
        viewModel.cambiarModo(ModoAuth.REGISTRO)
        viewModel.onNombreChange("Valentina Torres")
        viewModel.onCorreoChange("valentina@pizzeria.cl")
        viewModel.onTelefonoChange("+56 9 6543 2109")
        viewModel.onDireccionChange("Av. Apoquindo 4500, Las Condes")
        viewModel.onMasaFavoritaChange(TipoMasaFavorita.BORDE_ALVEOLAR)
        viewModel.onPreferenciasChange("Sin cebolla")
        viewModel.onContraseniaChange("Cliente2026")
        viewModel.onConfirmacionChange("Cliente2026")

        assertTrue(viewModel.uiState.value.registroValido)
        val nuevaCuenta = viewModel.ejecutarRegistroCliente()

        assertNotNull(nuevaCuenta)
        assertEquals(RolUsuario.CLIENTE, nuevaCuenta?.rol)
        assertEquals("valentina@pizzeria.cl", viewModel.sesionActiva.value?.cuenta?.correo)
        assertFalse(viewModel.uiState.value.esError)
    }

    @Test
    fun flujoCompletoRecuperacionContrasenia_permiteIngresarConNuevaClave() = runBlocking {
        var otpNotificado: String? = null
        viewModel.cambiarModo(ModoAuth.RECUPERAR_CORREO)
        viewModel.onCorreoChange("admin@pizzeria.cl")

        val otp = viewModel.ejecutarSolicitudRecuperacion { _, codigo -> otpNotificado = codigo }
        assertNotNull(otp)
        assertEquals(otp, otpNotificado)
        assertEquals(ModoAuth.RECUPERAR_CODIGO, viewModel.uiState.value.modo)

        viewModel.onCodigoOtpChange(otp!!)
        assertTrue(viewModel.ejecutarVerificacionCodigo())
        assertEquals(ModoAuth.RECUPERAR_NUEVA_CLAVE, viewModel.uiState.value.modo)

        viewModel.onContraseniaChange("NuevaAdmin99")
        viewModel.onConfirmacionChange("NuevaAdmin99")
        assertTrue(viewModel.ejecutarRestablecimientoContrasenia())
        assertEquals(ModoAuth.LOGIN, viewModel.uiState.value.modo)

        viewModel.onContraseniaChange("NuevaAdmin99")
        val cuenta = viewModel.ejecutarInicioSesion()
        assertNotNull(cuenta)
        assertEquals("admin@pizzeria.cl", cuenta?.correo)
    }
}
