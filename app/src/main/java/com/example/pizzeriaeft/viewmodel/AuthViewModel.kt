package com.example.pizzeriaeft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaeft.model.CuentaUsuario
import com.example.pizzeriaeft.model.SesionActiva
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.AuthRepository
import com.example.pizzeriaeft.util.NivelSeguridadContrasenia
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Seguridad
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pantallas internas del flujo de autenticación y recuperación completa de contraseña. */
enum class ModoAuth {
    LOGIN,
    REGISTRO,
    RECUPERAR_CORREO,
    RECUPERAR_CODIGO,
    RECUPERAR_NUEVA_CLAVE
}

/**
 * Estado inmutable y completo de la pantalla de autenticación.
 */
data class AuthUiState(
    val modo: ModoAuth = ModoAuth.LOGIN,
    val nombre: String = "",
    val correo: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val preferenciasCompra: String = "",
    val masaFavorita: TipoMasaFavorita = TipoMasaFavorita.MASA_MADRE,
    val contrasenia: String = "",
    val confirmacionContrasenia: String = "",
    val codigoOtpIngresado: String = "",
    val codigoOtpEmitidoDemo: String? = null,
    val correoEnmascarado: String = "",
    val mostrarContrasenia: Boolean = false,
    val cargando: Boolean = false,
    val mensajeCarga: String = "",
    val mensajeEstado: String = "",
    val esError: Boolean = false
) {
    val errorNombre: String?
        get() = if (nombre.isNotEmpty()) Validaciones.validarNombre(nombre) else null

    val errorCorreo: String?
        get() = if (correo.isNotEmpty()) Validaciones.validarCorreo(correo) else null

    val errorTelefono: String?
        get() = if (telefono.isNotEmpty()) Validaciones.validarTelefono(telefono) else null

    val errorDireccion: String?
        get() = if (direccion.isNotEmpty()) Validaciones.validarDireccion(direccion) else null

    val errorContraseniaRegistro: String?
        get() = if (contrasenia.isNotEmpty()) Validaciones.validarContrasenia(contrasenia) else null

    val errorConfirmacion: String?
        get() = if (confirmacionContrasenia.isNotEmpty()) {
            Validaciones.validarConfirmacionContrasenia(contrasenia, confirmacionContrasenia)
        } else null

    val errorOtp: String?
        get() = if (codigoOtpIngresado.isNotEmpty()) Validaciones.validarCodigoOtp(codigoOtpIngresado) else null

    val fortalezaContrasenia: NivelSeguridadContrasenia
        get() = Seguridad.evaluarFortaleza(contrasenia)

    val loginValido: Boolean
        get() = Validaciones.validarCorreo(correo) == null && contrasenia.isNotBlank()

    val registroValido: Boolean
        get() = Validaciones.validarNombre(nombre) == null &&
            Validaciones.validarCorreo(correo) == null &&
            Validaciones.validarTelefono(telefono) == null &&
            Validaciones.validarDireccion(direccion) == null &&
            Validaciones.validarContrasenia(contrasenia) == null &&
            Validaciones.validarConfirmacionContrasenia(contrasenia, confirmacionContrasenia) == null
}

/**
 * ViewModel responsable del inicio de sesión seguro, registro de clientes
 * y flujo de recuperación de contraseña en 3 etapas (SRP + DIP).
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val demoraSimuladaMs: Long = 350L
) : ViewModel() {

    val sesionActiva: StateFlow<SesionActiva?> = authRepository.sesionActiva

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun cambiarModo(nuevoModo: ModoAuth) {
        _uiState.update { actual ->
            actual.copy(
                modo = nuevoModo,
                contrasenia = "",
                confirmacionContrasenia = "",
                codigoOtpIngresado = "",
                mensajeEstado = "",
                esError = false
            )
        }
    }

    fun onNombreChange(valor: String) = _uiState.update { it.copy(nombre = valor) }
    fun onCorreoChange(valor: String) = _uiState.update { it.copy(correo = valor) }
    fun onTelefonoChange(valor: String) = _uiState.update { it.copy(telefono = valor) }
    fun onDireccionChange(valor: String) = _uiState.update { it.copy(direccion = valor) }
    fun onPreferenciasChange(valor: String) = _uiState.update { it.copy(preferenciasCompra = valor) }
    fun onMasaFavoritaChange(masa: TipoMasaFavorita) = _uiState.update { it.copy(masaFavorita = masa) }
    fun onContraseniaChange(valor: String) = _uiState.update { it.copy(contrasenia = valor) }
    fun onConfirmacionChange(valor: String) = _uiState.update { it.copy(confirmacionContrasenia = valor) }
    fun onCodigoOtpChange(valor: String) = _uiState.update { it.copy(codigoOtpIngresado = valor.filter { c -> c.isDigit() }.take(6)) }
    fun alternarVisibilidadContrasenia() = _uiState.update { it.copy(mostrarContrasenia = !it.mostrarContrasenia) }
    fun limpiarMensaje() = _uiState.update { it.copy(mensajeEstado = "", esError = false) }

    /** Rellena credenciales válidas de Personal Autorizado para demostración ágil. */
    fun rellenarDemoPersonal() {
        _uiState.update {
            it.copy(
                modo = ModoAuth.LOGIN,
                correo = "admin@pizzeria.cl",
                contrasenia = "Admin1234",
                mensajeEstado = "Credenciales de Personal Autorizado cargadas.",
                esError = false
            )
        }
    }

    /** Rellena credenciales válidas del Portal Cliente para demostración ágil. */
    fun rellenarDemoCliente() {
        _uiState.update {
            it.copy(
                modo = ModoAuth.LOGIN,
                correo = "carolina@pizzeria.cl",
                contrasenia = "Cliente1234",
                mensajeEstado = "Credenciales de Cliente VIP cargadas.",
                esError = false
            )
        }
    }

    fun iniciarSesion(onExito: (CuentaUsuario) -> Unit = {}) {
        viewModelScope.launch {
            ejecutarInicioSesion(onExito)
        }
    }

    internal suspend fun ejecutarInicioSesion(onExito: (CuentaUsuario) -> Unit = {}): CuentaUsuario? {
        val estado = _uiState.value
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Verificando credenciales seguras...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val cuenta = authRepository.iniciarSesion(estado.correo, estado.contrasenia)
            _uiState.update {
                it.copy(
                    contrasenia = "",
                    mensajeEstado = "Bienvenido/a, ${cuenta.nombre} (${cuenta.rol.etiqueta}).",
                    esError = false
                )
            }
            onExito(cuenta)
            cuenta
        } catch (e: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = e.mensajeUsuario, esError = true) }
            null
        } catch (e: Exception) {
            _uiState.update { it.copy(mensajeEstado = "Error inesperado al iniciar sesión: ${e.message}", esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun registrarCliente(onExito: (CuentaUsuario) -> Unit = {}) {
        viewModelScope.launch {
            ejecutarRegistroCliente(onExito)
        }
    }

    internal suspend fun ejecutarRegistroCliente(onExito: (CuentaUsuario) -> Unit = {}): CuentaUsuario? {
        val e = _uiState.value
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Creando cuenta y cifrando contraseña...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val cuenta = authRepository.registrarCliente(
                nombre = e.nombre,
                correo = e.correo,
                telefono = e.telefono,
                direccion = e.direccion,
                contrasenia = e.contrasenia,
                confirmacionContrasenia = e.confirmacionContrasenia,
                masaFavorita = e.masaFavorita,
                preferenciasCompra = e.preferenciasCompra
            )
            _uiState.update {
                it.copy(
                    contrasenia = "",
                    confirmacionContrasenia = "",
                    mensajeEstado = "¡Cuenta creada con éxito! Bienvenido/a, ${cuenta.nombre}.",
                    esError = false
                )
            }
            onExito(cuenta)
            cuenta
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } catch (ex: Exception) {
            _uiState.update { it.copy(mensajeEstado = "No se pudo completar el registro: ${ex.message}", esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun solicitarCodigoRecuperacion(onOtpEmitido: (correo: String, codigo: String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            ejecutarSolicitudRecuperacion(onOtpEmitido)
        }
    }

    internal suspend fun ejecutarSolicitudRecuperacion(
        onOtpEmitido: (correo: String, codigo: String) -> Unit = { _, _ -> }
    ): String? {
        val correo = _uiState.value.correo
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Generando código temporal de 6 dígitos...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val solicitud = authRepository.solicitarRecuperacionContrasenia(correo)
            val enmascarado = Seguridad.enmascararCorreo(solicitud.correo)
            _uiState.update {
                it.copy(
                    modo = ModoAuth.RECUPERAR_CODIGO,
                    codigoOtpEmitidoDemo = solicitud.codigoOtp,
                    codigoOtpIngresado = "",
                    correoEnmascarado = enmascarado,
                    mensajeEstado = "Código de 6 dígitos enviado a $enmascarado (revisa la notificación del sistema).",
                    esError = false
                )
            }
            onOtpEmitido(solicitud.correo, solicitud.codigoOtp)
            solicitud.codigoOtp
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun verificarCodigoRecuperacion() {
        viewModelScope.launch {
            ejecutarVerificacionCodigo()
        }
    }

    internal suspend fun ejecutarVerificacionCodigo(): Boolean {
        val estado = _uiState.value
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Validando código de seguridad...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            authRepository.verificarCodigoRecuperacion(estado.correo, estado.codigoOtpIngresado)
            _uiState.update {
                it.copy(
                    modo = ModoAuth.RECUPERAR_NUEVA_CLAVE,
                    contrasenia = "",
                    confirmacionContrasenia = "",
                    mensajeEstado = "Código verificado. Define ahora tu nueva contraseña segura.",
                    esError = false
                )
            }
            true
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            false
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun restablecerContrasenia() {
        viewModelScope.launch {
            ejecutarRestablecimientoContrasenia()
        }
    }

    internal suspend fun ejecutarRestablecimientoContrasenia(): Boolean {
        val estado = _uiState.value
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Actualizando contraseña con SHA-256...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            authRepository.restablecerContrasenia(
                correo = estado.correo,
                codigoOtp = estado.codigoOtpIngresado,
                nuevaContrasenia = estado.contrasenia,
                confirmacion = estado.confirmacionContrasenia
            )
            _uiState.update {
                it.copy(
                    modo = ModoAuth.LOGIN,
                    contrasenia = "",
                    confirmacionContrasenia = "",
                    codigoOtpIngresado = "",
                    codigoOtpEmitidoDemo = null,
                    mensajeEstado = "¡Contraseña restablecida con éxito! Ya puedes iniciar sesión con tu nueva clave.",
                    esError = false
                )
            }
            true
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            false
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun cerrarSesion() {
        authRepository.cerrarSesion()
        _uiState.value = AuthUiState(
            modo = ModoAuth.LOGIN,
            mensajeEstado = "Sesión cerrada de forma segura.",
            esError = false
        )
    }
}
