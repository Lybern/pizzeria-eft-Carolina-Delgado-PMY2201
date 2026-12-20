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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.pizzeriaeft.intent.IntentExtras
import com.example.pizzeriaeft.service.PedidoNotificacionService
import com.example.pizzeriaeft.view.NuevoPedidoScreen
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.viewmodel.PedidosViewModel

/**
 * Segunda Activity (`NuevoPedidoActivity`) dedicada a la personalización y registro de pedidos.
 *
 * Soporta dos vías de apertura:
 * 1. **Intent explícito** desde [MainActivity] recibiendo `EXTRA_CLIENTE_ID` y/o `EXTRA_PIZZA_ID`.
 * 2. **Intent implícito `ACTION_SEND` (`text/plain`)** desde aplicaciones externas (WhatsApp, Notas,
 *    correo), precargando el texto compartido como instrucciones/preferencias de entrega.
 */
class NuevoPedidoActivity : ComponentActivity() {

    private val app: PizzeriaApplication
        get() = application as PizzeriaApplication

    private val pedidosViewModel: PedidosViewModel by viewModels { app.viewModelFactory }

    private var textoExternoRecibido by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onCreate (action=${intent?.action})")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        procesarIntentEntrante(intent)

        val actorActual = app.container.authRepository.sesionActiva.value?.cuenta?.nombre
            ?: "Personal PizzeriaApp"

        setContent {
            PizzeriaEftTheme {
                NuevoPedidoScreen(
                    viewModel = pedidosViewModel,
                    actorActual = actorActual,
                    textoExternoRecibido = textoExternoRecibido,
                    onVolver = { finish() },
                    onPedidoCreado = { pedido ->
                        PedidoNotificacionService.iniciarNotificacionPedido(
                            context = this@NuevoPedidoActivity,
                            pedido = pedido
                        )
                    },
                    onCompartirPedido = { pedido ->
                        IntentExtras.compartirTexto(
                            context = this@NuevoPedidoActivity,
                            asunto = "Comprobante Pedido #${pedido.codigoCorto}",
                            contenido = pedido.resumenParaCompartir()
                        )
                    },
                    onAbrirSeguimientoPedido = { codigoCorto ->
                        IntentExtras.abrirEnlaceConfirmacionPedido(
                            context = this@NuevoPedidoActivity,
                            codigoCorto = codigoCorto
                        )
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onNewIntent (action=${intent.action})")
        setIntent(intent)
        procesarIntentEntrante(intent)
    }

    private fun procesarIntentEntrante(intentEntrante: Intent?) {
        if (intentEntrante == null) return
        val clienteId = intentEntrante.getStringExtra(IntentExtras.EXTRA_CLIENTE_ID)
            ?: app.container.authRepository.sesionActiva.value?.cuenta?.clienteId
        val pizzaId = intentEntrante.getIntExtra(IntentExtras.EXTRA_PIZZA_ID, 0)

        val textoCompartido = if (
            intentEntrante.action == Intent.ACTION_SEND &&
            intentEntrante.type?.startsWith("text/") == true
        ) {
            intentEntrante.getStringExtra(Intent.EXTRA_TEXT)?.trim()
        } else {
            intentEntrante.getStringExtra(IntentExtras.EXTRA_TEXTO_COMPARTIDO)?.trim()
        }

        textoExternoRecibido = textoCompartido?.takeIf { it.isNotBlank() }
        pedidosViewModel.precargarDesdeIntent(
            clienteId = clienteId,
            pizzaId = pizzaId,
            textoExterno = textoExternoRecibido
        )
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onStart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onPause")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onStop")
    }

    override fun onRestart() {
        super.onRestart()
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onRestart")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG_CICLO, "NuevoPedidoActivity -> onDestroy")
    }

    companion object {
        private const val TAG_CICLO = "CicloVida"
    }
}
