package com.example.pizzeriaeft.receiver

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import com.example.pizzeriaeft.util.FormatoFecha
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Estado observable en tiempo real de los eventos capturados por [SistemaEventosReceiver]
 * y las tareas en segundo plano ejecutadas por `PedidoNotificacionService`.
 */
data class EstadoSistemaUi(
    val wifiConectado: Boolean = true,
    val modoAvionActivo: Boolean = false,
    val bateriaBaja: Boolean = false,
    val servicioEnEjecucion: Boolean = false,
    val ultimoMensajeSistema: String = "Conectado · Listo para sincronizar pedidos",
    val ultimoMensajeServicio: String = "Servicio automático en espera de eventos",
    val historialEventos: List<String> = emptyList()
)

/**
 * Puente reactivo (`StateFlow`) entre componentes nativos Android (`BroadcastReceiver` y `Service`)
 * y las pantallas declarativas en Jetpack Compose.
 */
object MonitorSistema {
    private const val MAX_EVENTOS = 10

    private val _estado = MutableStateFlow(EstadoSistemaUi())
    val estado: StateFlow<EstadoSistemaUi> = _estado.asStateFlow()

    fun actualizarEstadoInicial(context: Context) {
        val modoAvion = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)
        val wifi = tieneWifiActivo(context)
        val resumen = when {
            modoAvion -> "Modo avión activo · Sincronización en pausa"
            wifi -> "Wi-Fi conectado · Sincronización automática activa"
            else -> "Sin Wi-Fi · Operando en modo local con respaldo SQLite"
        }
        _estado.update { actual ->
            actual.copy(
                wifiConectado = wifi,
                modoAvionActivo = modoAvion,
                ultimoMensajeSistema = resumen
            )
        }
    }

    fun registrarCambioWifi(wifiActivo: Boolean) {
        val msg = if (wifiActivo) {
            "Wi-Fi conectado: sincronizando pedidos con SQLite..."
        } else {
            "Wi-Fi desconectado: los pedidos continúan respaldados localmente."
        }
        agregarEvento(msg) { actual ->
            actual.copy(wifiConectado = wifiActivo, ultimoMensajeSistema = msg)
        }
    }

    fun registrarModoAvion(activo: Boolean) {
        val msg = if (activo) {
            "Modo avión activado: alertas externas pausadas temporalmente."
        } else {
            "Modo avión desactivado: conectividad restaurada."
        }
        agregarEvento(msg) { actual ->
            actual.copy(modoAvionActivo = activo, ultimoMensajeSistema = msg)
        }
    }

    fun registrarBateriaBaja() {
        val msg = "Batería baja detectada: reduciendo frecuencia de sincronización."
        agregarEvento(msg) { actual ->
            actual.copy(bateriaBaja = true, ultimoMensajeSistema = msg)
        }
    }

    fun registrarEstadoServicio(enEjecucion: Boolean, mensaje: String) {
        agregarEvento(mensaje) { actual ->
            actual.copy(
                servicioEnEjecucion = enEjecucion,
                ultimoMensajeServicio = mensaje
            )
        }
    }

    fun registrarBroadcastPedido(mensaje: String) {
        agregarEvento(mensaje) { actual ->
            actual.copy(ultimoMensajeSistema = mensaje)
        }
    }

    fun tieneWifiActivo(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val redActiva = cm.activeNetwork ?: return false
        val capacidades = cm.getNetworkCapabilities(redActiva) ?: return false
        capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    private fun agregarEvento(
        texto: String,
        transformar: (EstadoSistemaUi) -> EstadoSistemaUi
    ) {
        val hora = FormatoFecha.hora(System.currentTimeMillis())
        val entrada = "[$hora] $texto"
        _estado.update { actual ->
            val nuevoHistorial = (listOf(entrada) + actual.historialEventos).take(MAX_EVENTOS)
            transformar(actual).copy(historialEventos = nuevoHistorial)
        }
    }
}
