package com.example.pizzeriaeft

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaeft.di.AppContainer
import com.example.pizzeriaeft.di.AppContainerLocal
import com.example.pizzeriaeft.di.PizzeriaViewModelFactory
import com.example.pizzeriaeft.provider.PedidosContract
import com.example.pizzeriaeft.provider.PedidosDatabaseHelper
import com.example.pizzeriaeft.receiver.MonitorSistema
import com.example.pizzeriaeft.receiver.SistemaEventosReceiver
import com.example.pizzeriaeft.repository.PedidoRepositoryLocal
import com.example.pizzeriaeft.service.PedidoNotificacionService

/**
 * Punto de inicialización global de Napoli Brava.
 *
 * Responsabilidades:
 * 1. Construir el contenedor de dependencias [AppContainer] y [viewModelFactory] (DIP).
 * 2. Crear los canales de notificación Android (`Pedidos` y `Promociones/Seguridad`).
 * 3. Registrar [SistemaEventosReceiver] y un [ConnectivityManager.NetworkCallback] de Wi-Fi
 *    a nivel de aplicación para reaccionar a cambios de red, modo avión, batería baja y
 *    broadcasts de pedidos incluso cuando las Activities están en segundo plano.
 * 4. Conectar el hook reactivo [PedidoRepositoryLocal.onPedidosActualizados] hacia
 *    [PedidosDatabaseHelper] para mantener `PedidosContentProvider` siempre sincronizado con SQLite.
 */
class PizzeriaApplication : Application() {

    lateinit var container: AppContainer
        private set

    lateinit var viewModelFactory: ViewModelProvider.Factory
        private set

    private val sistemaReceiver = SistemaEventosReceiver()
    private var receiverRegistrado = false
    private var wifiNetworkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        container = AppContainerLocal()
        viewModelFactory = PizzeriaViewModelFactory(container)

        PedidoNotificacionService.asegurarCanalesNotificacion(this)
        MonitorSistema.actualizarEstadoInicial(this)
        registrarEventosDeSistemaEnAplicacion()
        registrarMonitorWifiEnSegundoPlano()

        val dbHelper = PedidosDatabaseHelper(this)
        dbHelper.sincronizarDesdeLista(PedidoRepositoryLocal.obtenerTodos())
        PedidoRepositoryLocal.onPedidosActualizados = { pedidos ->
            dbHelper.sincronizarDesdeLista(pedidos)
            contentResolver.notifyChange(PedidosContract.CONTENT_URI, null)
        }
    }

    /**
     * Registra [SistemaEventosReceiver] con alcance de proceso (`Application`) para capturar
     * modo avión, batería baja y confirmaciones del Service aunque no haya Activity en primer plano.
     */
    private fun registrarEventosDeSistemaEnAplicacion() {
        if (receiverRegistrado) return
        runCatching {
            ContextCompat.registerReceiver(
                this,
                sistemaReceiver,
                SistemaEventosReceiver.crearIntentFilter(),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistrado = true
            Log.d(TAG, "SistemaEventosReceiver registrado a nivel de Application")
        }.onFailure { error ->
            Log.w(TAG, "No fue posible registrar SistemaEventosReceiver: ${error.message}")
        }
    }

    /**
     * Registra un [ConnectivityManager.NetworkCallback] moderno para `TRANSPORT_WIFI`,
     * disparando la sincronización automática vía [PedidoNotificacionService] al recuperar conexión
     * incluso con la aplicación en segundo plano.
     */
    private fun registrarMonitorWifiEnSegundoPlano() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val solicitudWifi = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                Log.d(TAG, "NetworkCallback -> Wi-Fi disponible")
                MonitorSistema.registrarCambioWifi(true)
                if (!MonitorSistema.estado.value.modoAvionActivo) {
                    PedidoNotificacionService.iniciarSincronizacion(
                        context = applicationContext,
                        origen = "Wi-Fi conectado"
                    )
                }
            }

            override fun onLost(network: Network) {
                Log.d(TAG, "NetworkCallback -> Wi-Fi perdido")
                MonitorSistema.registrarCambioWifi(false)
            }
        }

        runCatching {
            cm.registerNetworkCallback(solicitudWifi, callback)
            wifiNetworkCallback = callback
            Log.d(TAG, "NetworkCallback Wi-Fi registrado a nivel de Application")
        }.onFailure { error ->
            Log.w(TAG, "No fue posible registrar NetworkCallback Wi-Fi: ${error.message}")
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        if (receiverRegistrado) {
            runCatching { unregisterReceiver(sistemaReceiver) }
            receiverRegistrado = false
        }
        wifiNetworkCallback?.let { cb ->
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { cm?.unregisterNetworkCallback(cb) }
            wifiNetworkCallback = null
        }
    }

    companion object {
        private const val TAG = "PizzeriaApp"
    }
}
