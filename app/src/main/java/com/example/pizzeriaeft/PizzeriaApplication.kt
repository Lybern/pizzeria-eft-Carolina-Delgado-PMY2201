package com.example.pizzeriaeft

import android.app.Application
import com.example.pizzeriaeft.di.AppContainer
import com.example.pizzeriaeft.di.AppContainerLocal
import com.example.pizzeriaeft.provider.PedidosContract
import com.example.pizzeriaeft.provider.PedidosDatabaseHelper
import com.example.pizzeriaeft.receiver.MonitorSistema
import com.example.pizzeriaeft.repository.PedidoRepositoryLocal
import com.example.pizzeriaeft.service.PedidoNotificacionService

/**
 * Punto de inicialización global de PizzeriaApp · Artisan Leña.
 *
 * Responsabilidades:
 * 1. Construir el contenedor de dependencias [AppContainer] (DIP).
 * 2. Crear los canales de notificación Android (`Pedidos` y `Promociones/Seguridad`).
 * 3. Leer el estado inicial de conectividad para [MonitorSistema] (`BroadcastReceiver`).
 * 4. Conectar el hook reactivo [PedidoRepositoryLocal.onPedidosActualizados] hacia
 *    [PedidosDatabaseHelper] para mantener `PedidosContentProvider` siempre sincronizado con SQLite.
 */
class PizzeriaApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainerLocal()

        PedidoNotificacionService.asegurarCanalesNotificacion(this)
        MonitorSistema.actualizarEstadoInicial(this)

        val dbHelper = PedidosDatabaseHelper(this)
        dbHelper.sincronizarDesdeLista(PedidoRepositoryLocal.obtenerTodos())
        PedidoRepositoryLocal.onPedidosActualizados = { pedidos ->
            dbHelper.sincronizarDesdeLista(pedidos)
            contentResolver.notifyChange(PedidosContract.CONTENT_URI, null)
        }
    }
}
