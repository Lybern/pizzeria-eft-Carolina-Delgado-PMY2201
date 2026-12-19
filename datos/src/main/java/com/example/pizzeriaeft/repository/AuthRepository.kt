package com.example.pizzeriaeft.repository

import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.CuentaUsuario
import com.example.pizzeriaeft.model.RolUsuario
import com.example.pizzeriaeft.model.SesionActiva
import com.example.pizzeriaeft.model.SolicitudRecuperacion
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.model.TipoNotificacion
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Seguridad
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Contrato de autenticación, registro seguro y recuperación completa de contraseñas.
 */
interface AuthRepository {
    val sesionActiva: StateFlow<SesionActiva?>
    val cuentas: StateFlow<List<CuentaUsuario>>

    /** Autentica credenciales verificando hash SHA-256 + salt y política de intentos fallidos. */
    fun iniciarSesion(correo: String, contrasenia: String): CuentaUsuario

    /** Registra un nuevo cliente con contraseña hasheada e inicia sesión automáticamente. */
    fun registrarCliente(
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String,
        contrasenia: String,
        confirmacionContrasenia: String,
        masaFavorita: TipoMasaFavorita = TipoMasaFavorita.MASA_MADRE,
        preferenciasCompra: String = "Sin preferencias especiales"
    ): CuentaUsuario

    /** Paso 1 de recuperación: valida correo registrado y emite un código OTP temporal de 6 dígitos. */
    fun solicitarRecuperacionContrasenia(correo: String): SolicitudRecuperacion

    /** Paso 2 de recuperación: verifica que el código OTP sea válido y no haya expirado. */
    fun verificarCodigoRecuperacion(correo: String, codigoOtp: String): Boolean

    /** Paso 3 de recuperación: actualiza la contraseña con nuevo hash SHA-256 + salt y limpia el OTP. */
    fun restablecerContrasenia(
        correo: String,
        codigoOtp: String,
        nuevaContrasenia: String,
        confirmacion: String
    )

    fun cerrarSesion()
    fun reiniciarDatosBase()
}

/**
 * Implementación reactiva local de [AuthRepository].
 *
 * Incluye cuentas preconfiguradas con contraseñas protegidas mediante SHA-256 + salt:
 * - **Personal Autorizado:** `admin@pizzeria.cl` / `Admin1234` y `chef@pizzeria.cl` / `Chef1234`
 * - **Clientes:** `carolina@pizzeria.cl` / `Cliente1234`, `valentina@pizzeria.cl` / `Cliente1234`,
 *   `gonzalo@pizzeria.cl` / `Cliente1234`.
 */
object AuthRepositoryLocal : AuthRepository {

    const val MAX_INTENTOS_FALLIDOS = 5
    private const val BLOQUEO_TEMPORAL_MS = 60_000L
    private const val VIGENCIA_OTP_MS = 10 * 60_000L

    private val _cuentas = MutableStateFlow(crearSemillaCuentas())
    override val cuentas: StateFlow<List<CuentaUsuario>> = _cuentas.asStateFlow()

    private val _sesionActiva = MutableStateFlow<SesionActiva?>(null)
    override val sesionActiva: StateFlow<SesionActiva?> = _sesionActiva.asStateFlow()

    private val solicitudesRecuperacion = mutableMapOf<String, SolicitudRecuperacion>()

    override fun iniciarSesion(correo: String, contrasenia: String): CuentaUsuario {
        Validaciones.validarCorreo(correo)?.let {
            throw PizzeriaException.ValidacionException("correo", it)
        }
        if (contrasenia.isBlank()) {
            throw PizzeriaException.ValidacionException("contrasenia", "Ingresa tu contraseña.")
        }

        val correoNormalizado = correo.trim().lowercase()
        val cuenta = _cuentas.value.find { it.correo.equals(correoNormalizado, ignoreCase = true) }
            ?: throw PizzeriaException.AutenticacionException(
                "No existe una cuenta registrada con el correo $correoNormalizado."
            )

        val ahora = System.currentTimeMillis()
        if (cuenta.estaBloqueada(ahora)) {
            val seg = cuenta.segundosRestantesBloqueo(ahora)
            throw PizzeriaException.AutenticacionException(
                "Cuenta bloqueada temporalmente por intentos fallidos. Espera ${seg}s o usa 'Recuperar contraseña'."
            )
        }

        val claveValida = Seguridad.verificarContrasenia(contrasenia, cuenta.hashContrasenia)
        if (!claveValida) {
            val nuevosIntentos = cuenta.intentosFallidos + 1
            val bloqueoHasta = if (nuevosIntentos >= MAX_INTENTOS_FALLIDOS) ahora + BLOQUEO_TEMPORAL_MS else 0L
            val cuentaActualizada = cuenta.copy(
                intentosFallidos = nuevosIntentos,
                bloqueadaHastaEpochMs = bloqueoHasta
            )
            reemplazarCuenta(cuentaActualizada)

            val restantes = (MAX_INTENTOS_FALLIDOS - nuevosIntentos).coerceAtLeast(0)
            val mensaje = if (restantes == 0) {
                "Demasiados intentos fallidos. Cuenta bloqueada 60 segundos; puedes restablecer tu contraseña."
            } else {
                "Contraseña incorrecta. Te quedan $restantes intento(s) antes del bloqueo temporal."
            }
            throw PizzeriaException.AutenticacionException(mensaje)
        }

        val cuentaLimpia = cuenta.copy(intentosFallidos = 0, bloqueadaHastaEpochMs = 0L)
        reemplazarCuenta(cuentaLimpia)
        _sesionActiva.value = SesionActiva(cuenta = cuentaLimpia, inicioEpochMs = ahora)
        return cuentaLimpia
    }

    override fun registrarCliente(
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String,
        contrasenia: String,
        confirmacionContrasenia: String,
        masaFavorita: TipoMasaFavorita,
        preferenciasCompra: String
    ): CuentaUsuario {
        Validaciones.validarContrasenia(contrasenia)?.let {
            throw PizzeriaException.ValidacionException("contrasenia", it)
        }
        Validaciones.validarConfirmacionContrasenia(contrasenia, confirmacionContrasenia)?.let {
            throw PizzeriaException.ValidacionException("confirmacion", it)
        }

        val correoLimpio = correo.trim().lowercase()
        if (_cuentas.value.any { it.correo.equals(correoLimpio, ignoreCase = true) }) {
            throw PizzeriaException.EntidadDuplicadaException(
                entidad = "Cuenta",
                mensaje = "El correo $correoLimpio ya posee una cuenta. Inicia sesión o recupera tu contraseña."
            )
        }

        // Reutiliza o crea el registro de cliente en ClienteRepositoryLocal
        val cliente = ClienteRepositoryLocal.buscarPorCorreo(correoLimpio)
            ?: ClienteRepositoryLocal.crear(
                nombre = nombre,
                telefono = telefono,
                correo = correoLimpio,
                direccion = direccion,
                preferenciasCompra = preferenciasCompra,
                masaFavorita = masaFavorita,
                categoria = CategoriaCliente.NUEVO
            )

        val nuevaCuenta = CuentaUsuario(
            id = "usr-${UUID.randomUUID().toString().take(8)}",
            nombre = cliente.nombre,
            correo = cliente.correo,
            telefono = cliente.telefono,
            hashContrasenia = Seguridad.hashContrasenia(contrasenia),
            rol = RolUsuario.CLIENTE,
            clienteId = cliente.id
        )
        _cuentas.value = _cuentas.value + nuevaCuenta
        _sesionActiva.value = SesionActiva(cuenta = nuevaCuenta)

        NotificacionRepositoryLocal.registrar(
            destinatarioCorreo = nuevaCuenta.correo,
            titulo = "¡Bienvenido/a a Artisan Leña!",
            mensaje = "Tu cuenta fue creada con éxito. Disfruta tu focaccia de cortesía y 15% DCTO de temporada.",
            tipo = TipoNotificacion.PROMOCION
        )
        return nuevaCuenta
    }

    override fun solicitarRecuperacionContrasenia(correo: String): SolicitudRecuperacion {
        Validaciones.validarCorreo(correo)?.let {
            throw PizzeriaException.ValidacionException("correo", it)
        }
        val correoNormalizado = correo.trim().lowercase()
        val cuenta = _cuentas.value.find { it.correo.equals(correoNormalizado, ignoreCase = true) }
            ?: throw PizzeriaException.RecuperacionException(
                "No encontramos ninguna cuenta asociada al correo $correoNormalizado."
            )

        val solicitud = SolicitudRecuperacion(
            correo = cuenta.correo,
            codigoOtp = Seguridad.generarCodigoRecuperacion(),
            expiraEpochMs = System.currentTimeMillis() + VIGENCIA_OTP_MS,
            verificada = false
        )
        solicitudesRecuperacion[cuenta.correo] = solicitud

        NotificacionRepositoryLocal.registrar(
            destinatarioCorreo = cuenta.correo,
            titulo = "Código de recuperación de contraseña",
            mensaje = "Tu código temporal es ${solicitud.codigoOtp} (válido por 10 minutos).",
            tipo = TipoNotificacion.SEGURIDAD
        )
        return solicitud
    }

    override fun verificarCodigoRecuperacion(correo: String, codigoOtp: String): Boolean {
        Validaciones.validarCodigoOtp(codigoOtp)?.let {
            throw PizzeriaException.ValidacionException("codigoOtp", it)
        }
        val correoNormalizado = correo.trim().lowercase()
        val solicitud = solicitudesRecuperacion[correoNormalizado]
            ?: throw PizzeriaException.RecuperacionException(
                "No existe una solicitud de recuperación activa para $correoNormalizado. Solicita un código nuevo."
            )
        if (solicitud.estaExpirada()) {
            solicitudesRecuperacion.remove(correoNormalizado)
            throw PizzeriaException.RecuperacionException(
                "El código de verificación expiró. Solicita uno nuevo para continuar."
            )
        }
        if (solicitud.codigoOtp != codigoOtp.trim()) {
            throw PizzeriaException.RecuperacionException(
                "El código ingresado no coincide. Verifica los 6 dígitos e intenta nuevamente."
            )
        }

        solicitudesRecuperacion[correoNormalizado] = solicitud.copy(verificada = true)
        return true
    }

    override fun restablecerContrasenia(
        correo: String,
        codigoOtp: String,
        nuevaContrasenia: String,
        confirmacion: String
    ) {
        verificarCodigoRecuperacion(correo, codigoOtp)

        Validaciones.validarContrasenia(nuevaContrasenia)?.let {
            throw PizzeriaException.ValidacionException("nuevaContrasenia", it)
        }
        Validaciones.validarConfirmacionContrasenia(nuevaContrasenia, confirmacion)?.let {
            throw PizzeriaException.ValidacionException("confirmacion", it)
        }

        val correoNormalizado = correo.trim().lowercase()
        val cuenta = _cuentas.value.find { it.correo.equals(correoNormalizado, ignoreCase = true) }
            ?: throw PizzeriaException.RecuperacionException("La cuenta ya no existe.")

        if (Seguridad.verificarContrasenia(nuevaContrasenia, cuenta.hashContrasenia)) {
            throw PizzeriaException.RecuperacionException(
                "La nueva contraseña debe ser diferente a tu contraseña actual."
            )
        }

        val actualizada = cuenta.copy(
            hashContrasenia = Seguridad.hashContrasenia(nuevaContrasenia),
            intentosFallidos = 0,
            bloqueadaHastaEpochMs = 0L
        )
        reemplazarCuenta(actualizada)
        solicitudesRecuperacion.remove(correoNormalizado)

        NotificacionRepositoryLocal.registrar(
            destinatarioCorreo = actualizada.correo,
            titulo = "Contraseña restablecida con éxito",
            mensaje = "Tu contraseña ha sido actualizada de forma segura con cifrado SHA-256.",
            tipo = TipoNotificacion.SEGURIDAD
        )
    }

    override fun cerrarSesion() {
        _sesionActiva.value = null
    }

    override fun reiniciarDatosBase() {
        solicitudesRecuperacion.clear()
        _sesionActiva.value = null
        _cuentas.value = crearSemillaCuentas()
    }

    private fun reemplazarCuenta(cuenta: CuentaUsuario) {
        _cuentas.value = _cuentas.value.map { if (it.id == cuenta.id) cuenta else it }
    }

    private fun crearSemillaCuentas(): List<CuentaUsuario> = listOf(
        CuentaUsuario(
            id = "usr-admin",
            nombre = "Carolina Delgado",
            correo = "admin@pizzeria.cl",
            telefono = "+56 (9) 8765-4321",
            hashContrasenia = Seguridad.hashContrasenia("Admin1234"),
            rol = RolUsuario.PERSONAL
        ),
        CuentaUsuario(
            id = "usr-chef",
            nombre = "Marco Rossi · Maestro Pizzero",
            correo = "chef@pizzeria.cl",
            telefono = "+56 (9) 2233-4455",
            hashContrasenia = Seguridad.hashContrasenia("Chef1234"),
            rol = RolUsuario.PERSONAL
        ),
        CuentaUsuario(
            id = "usr-cli-1",
            nombre = "Carolina Delgado",
            correo = "carolina@pizzeria.cl",
            telefono = "+56 (9) 8765-4321",
            hashContrasenia = Seguridad.hashContrasenia("Cliente1234"),
            rol = RolUsuario.CLIENTE,
            clienteId = "cli-001"
        ),
        CuentaUsuario(
            id = "usr-cli-2",
            nombre = "Valentina Flores",
            correo = "valentina@pizzeria.cl",
            telefono = "+56 (9) 9123-4567",
            hashContrasenia = Seguridad.hashContrasenia("Cliente1234"),
            rol = RolUsuario.CLIENTE,
            clienteId = "cli-002"
        ),
        CuentaUsuario(
            id = "usr-cli-3",
            nombre = "Gonzalo Pérez",
            correo = "gonzalo@pizzeria.cl",
            telefono = "+56 (9) 7654-3210",
            hashContrasenia = Seguridad.hashContrasenia("Cliente1234"),
            rol = RolUsuario.CLIENTE,
            clienteId = "cli-003"
        )
    )
}
