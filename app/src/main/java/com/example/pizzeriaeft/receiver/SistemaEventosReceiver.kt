package com.example.pizzeriaeft.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.util.Log
import com.example.pizzeriaeft.intent.IntentExtras
import com.example.pizzeriaeft.service.PedidoNotificacionService

/**
 * Broadcast Receiver que reacciona en tiempo real a eventos del sistema Android y de la app:
 * - `ACTION_AIRPLANE_MODE_CHANGED`: pausa o reactiva la sincronización de pedidos.
 * - `CONNECTIVITY_ACTION` (Wi-Fi): dispara automáticamente [PedidoNotificacionService] al reconectar.
 * - `ACTION_BATTERY_LOW`: alerta reducción de tareas en segundo plano.
 * - `ACCION_BROADCAST_PEDIDO_ACTUALIZADO`: confirma notificaciones emitidas por el Service.
 */
class SistemaEventosReceiver : BroadcastReceiver() {

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent?) {
        val accion = intent?.action ?: return
        Log.d(TAG, "onReceive: accion=$accion")

        when (accion) {
            Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                val modoAvion = intent.getBooleanExtra("state", false)
                MonitorSistema.registrarModoAvion(modoAvion)
                if (!modoAvion && MonitorSistema.tieneWifiActivo(context)) {
                    PedidoNotificacionService.iniciarSincronizacion(
                        context = context,
                        origen = "Reconexión tras modo avión"
                    )
                }
            }

            ConnectivityManager.CONNECTIVITY_ACTION -> {
                val wifiActivo = MonitorSistema.tieneWifiActivo(context)
                MonitorSistema.registrarCambioWifi(wifiActivo)
                if (wifiActivo && !MonitorSistema.estado.value.modoAvionActivo) {
                    PedidoNotificacionService.iniciarSincronizacion(
                        context = context,
                        origen = "Wi-Fi conectado (BroadcastReceiver)"
                    )
                }
            }

            Intent.ACTION_BATTERY_LOW -> {
                MonitorSistema.registrarBateriaBaja()
            }

            IntentExtras.ACCION_BROADCAST_PEDIDO_ACTUALIZADO -> {
                val codigo = intent.getStringExtra(IntentExtras.EXTRA_PEDIDO_CODIGO) ?: "N/A"
                val estado = intent.getStringExtra(IntentExtras.EXTRA_PEDIDO_ESTADO) ?: "Actualizado"
                val texto = "Confirmación recibida: Pedido #$codigo → $estado."
                MonitorSistema.registrarBroadcastPedido(texto)
            }
        }
    }

    companion object {
        const val TAG = "EventosSistema"

        @Suppress("DEPRECATION")
        fun crearIntentFilter(): IntentFilter = IntentFilter().apply {
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(IntentExtras.ACCION_BROADCAST_PEDIDO_ACTUALIZADO)
        }
    }
}
