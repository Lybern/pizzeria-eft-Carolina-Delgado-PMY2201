package com.example.pizzeriaeft

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.pizzeriaeft.intent.IntentExtras
import com.example.pizzeriaeft.model.RolUsuario
import com.example.pizzeriaeft.receiver.MonitorSistema
import com.example.pizzeriaeft.receiver.SistemaEventosReceiver
import com.example.pizzeriaeft.service.PedidoNotificacionService
import com.example.pizzeriaeft.view.SeguimientoPedidosScreen
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.viewmodel.PedidosViewModel

/**
 * Tercera Activity (`SeguimientoPedidosActivity`) enfocada en:
 * - Seguimiento de pedidos en tiempo real.
 * - Recepción de **Deep Link** `ACTION_VIEW` con esquema personalizado `pizzeria://pedido/{codigo}`.
 * - Recepción de **Intent explícito** con filtros opcionales (`EXTRA_FILTRO_ESTADO`, `EXTRA_PEDIDO_CODIGO`).
 * - Consulta y exportación directa sobre `PedidosContentProvider` (SQLite + `ContentResolver`).
 * - Monitoreo en vivo de [SistemaEventosReceiver] y [PedidoNotificacionService].
 */
class SeguimientoPedidosActivity : ComponentActivity() {

    private val app: PizzeriaApplication
        get() = application as PizzeriaApplication

    private val pedidosViewModel: PedidosViewModel by viewModels { app.viewModelFactory }

    private val sistemaReceiver = SistemaEventosReceiver()
    private var receiverRegistrado = false
    private var origenEnlace by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onCreate (action=${intent?.action}, data=${intent?.data})")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        procesarIntentEntrante(intent)

        val sesion = app.container.authRepository.sesionActiva.value
        val modoPersonal = sesion == null || sesion.cuenta.rol == RolUsuario.PERSONAL

        setContent {
            PizzeriaEftTheme {
                val estadoSistema by MonitorSistema.estado.collectAsState()
                SeguimientoPedidosScreen(
                    viewModel = pedidosViewModel,
                    estadoSistema = estadoSistema,
                    modoPersonal = modoPersonal,
                    origenEnlace = origenEnlace,
                    onVolver = { finish() },
                    onSincronizarSistema = {
                        PedidoNotificacionService.iniciarSincronizacion(
                            context = this@SeguimientoPedidosActivity,
                            origen = "Seguimiento en Vivo"
                        )
                    },
                    onPedidoActualizado = { pedido ->
                        PedidoNotificacionService.iniciarNotificacionPedido(
                            context = this@SeguimientoPedidosActivity,
                            pedido = pedido
                        )
                    },
                    onCompartirTexto = { asunto, contenido ->
                        IntentExtras.compartirTexto(
                            context = this@SeguimientoPedidosActivity,
                            asunto = asunto,
                            contenido = contenido
                        )
                    },
                    onLlamarTelefono = { telefono ->
                        IntentExtras.llamarContacto(this@SeguimientoPedidosActivity, telefono)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onNewIntent (data=${intent.data})")
        setIntent(intent)
        procesarIntentEntrante(intent)
    }

    private fun procesarIntentEntrante(intentEntrante: Intent?) {
        if (intentEntrante == null) return
        val filtroEstado = intentEntrante.getStringExtra(IntentExtras.EXTRA_FILTRO_ESTADO)
        var codigoPedido = intentEntrante.getStringExtra(IntentExtras.EXTRA_PEDIDO_CODIGO)

        if (intentEntrante.action == Intent.ACTION_VIEW && intentEntrante.data != null) {
            val uri = intentEntrante.data!!
            origenEnlace = uri.toString()
            if (uri.scheme == IntentExtras.SCHEME_PEDIDO && uri.host == IntentExtras.HOST_PEDIDO) {
                codigoPedido = uri.lastPathSegment
                    ?: uri.getQueryParameter("codigo")
                    ?: codigoPedido
            }
        } else {
            origenEnlace = null
        }

        pedidosViewModel.aplicarParametrosSeguimiento(
            filtroEstadoTexto = filtroEstado,
            codigoPedido = codigoPedido
        )
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onStart")
        MonitorSistema.actualizarEstadoInicial(this)
        if (!receiverRegistrado) {
            ContextCompat.registerReceiver(
                this,
                sistemaReceiver,
                SistemaEventosReceiver.crearIntentFilter(),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistrado = true
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onPause")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onStop")
        if (receiverRegistrado) {
            runCatching { unregisterReceiver(sistemaReceiver) }
            receiverRegistrado = false
        }
    }

    override fun onRestart() {
        super.onRestart()
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onRestart")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG_CICLO, "SeguimientoPedidosActivity -> onDestroy")
    }

    companion object {
        private const val TAG_CICLO = "CicloVida"
    }
}
