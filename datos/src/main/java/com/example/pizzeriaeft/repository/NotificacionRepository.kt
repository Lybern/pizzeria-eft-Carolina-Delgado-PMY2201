package com.example.pizzeriaeft.repository

import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.NotificacionApp
import com.example.pizzeriaeft.model.TipoNotificacion
import com.example.pizzeriaeft.util.Promociones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Contrato de acceso a datos para la bandeja reactiva de notificaciones automáticas.
 */
interface NotificacionRepository {
    val notificaciones: StateFlow<List<NotificacionApp>>

    fun registrar(
        destinatarioCorreo: String?,
        titulo: String,
        mensaje: String,
        tipo: TipoNotificacion,
        codigoPedido: String? = null
    ): NotificacionApp

    fun marcarLeida(id: String)
    fun marcarTodasLeidas(correo: String?)
    fun eliminar(id: String)

    /**
     * Evalúa condiciones predefinidas (temporada promocional vigente o cliente frecuente)
     * y registra una alerta automática de promoción si aplica.
     */
    fun emitirPromocionAutomatica(cliente: Cliente? = null, fecha: LocalDate = LocalDate.now()): NotificacionApp?

    fun obtenerParaUsuario(correo: String?, esPersonal: Boolean): List<NotificacionApp>
    fun reiniciarDatosBase()
}

/**
 * Implementación reactiva local de [NotificacionRepository].
 */
object NotificacionRepositoryLocal : NotificacionRepository {

    private val _notificaciones = MutableStateFlow(crearSemillaNotificaciones())
    override val notificaciones: StateFlow<List<NotificacionApp>> = _notificaciones.asStateFlow()

    override fun registrar(
        destinatarioCorreo: String?,
        titulo: String,
        mensaje: String,
        tipo: TipoNotificacion,
        codigoPedido: String?
    ): NotificacionApp {
        val nueva = NotificacionApp(
            destinatarioCorreo = destinatarioCorreo?.trim()?.lowercase(),
            titulo = titulo.trim(),
            mensaje = mensaje.trim(),
            tipo = tipo,
            codigoPedido = codigoPedido
        )
        _notificaciones.value = listOf(nueva) + _notificaciones.value
        return nueva
    }

    override fun marcarLeida(id: String) {
        _notificaciones.value = _notificaciones.value.map {
            if (it.id == id) it.copy(leida = true) else it
        }
    }

    override fun marcarTodasLeidas(correo: String?) {
        _notificaciones.value = _notificaciones.value.map { n ->
            if (correo == null || n.destinatarioCorreo == null ||
                n.destinatarioCorreo.equals(correo, ignoreCase = true)
            ) {
                n.copy(leida = true)
            } else n
        }
    }

    override fun eliminar(id: String) {
        _notificaciones.value = _notificaciones.value.filterNot { it.id == id }
    }

    override fun emitirPromocionAutomatica(cliente: Cliente?, fecha: LocalDate): NotificacionApp? {
        val mensaje = Promociones.evaluarMensajePromocionAutomatica(
            fecha = fecha,
            pedidosPreviosCliente = cliente?.pedidosRealizados ?: 0
        ) ?: return null

        val titulo = if (cliente != null) {
            "Promoción especial para ${cliente.nombre.substringBefore(" ")}"
        } else {
            "Promoción Artisan Leña · -${Promociones.DESCUENTO_TEMPORADA_PORCENTAJE}%"
        }
        return registrar(
            destinatarioCorreo = cliente?.correo,
            titulo = titulo,
            mensaje = mensaje,
            tipo = TipoNotificacion.PROMOCION
        )
    }

    override fun obtenerParaUsuario(correo: String?, esPersonal: Boolean): List<NotificacionApp> {
        if (esPersonal) return _notificaciones.value
        return _notificaciones.value.filter { n ->
            n.destinatarioCorreo == null ||
                (correo != null && n.destinatarioCorreo.equals(correo, ignoreCase = true))
        }
    }

    override fun reiniciarDatosBase() {
        _notificaciones.value = crearSemillaNotificaciones()
    }

    private fun crearSemillaNotificaciones(): List<NotificacionApp> {
        val ahora = System.currentTimeMillis()
        return listOf(
            NotificacionApp(
                id = "not-01",
                destinatarioCorreo = null,
                titulo = "Semana Artisan Leña · 15% DCTO",
                mensaje = "Vigencia ${Promociones.descripcionVigencia()}: 15% automático en todo el menú + envío gratis sobre $ 25.000.",
                tipo = TipoNotificacion.PROMOCION,
                timestampEpochMs = ahora - 3_600_000L * 2
            ),
            NotificacionApp(
                id = "not-02",
                destinatarioCorreo = "valentina@pizzeria.cl",
                titulo = "Recordatorio: Tu pedido #PIZ103 está próximo a llegar",
                mensaje = "María López está a pocos minutos de Via Vesubio 14 con tu Quattro Formaggi al Tartufo.",
                tipo = TipoNotificacion.RECORDATORIO_ENTREGA,
                codigoPedido = "PIZ103",
                timestampEpochMs = ahora - 600_000L
            ),
            NotificacionApp(
                id = "not-03",
                destinatarioCorreo = "carolina@pizzeria.cl",
                titulo = "Pedido #PIZ101 en horno de leña",
                mensaje = "Estamos preparando tu Margherita di Bufala en masa madre 48h. Te avisaremos al salir a reparto.",
                tipo = TipoNotificacion.ESTADO_PEDIDO,
                codigoPedido = "PIZ101",
                timestampEpochMs = ahora - 1_200_000L
            )
        )
    }
}
