package com.example.pizzeriaeft

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.pizzeriaeft.intent.IntentExtras
import com.example.pizzeriaeft.model.RolUsuario
import com.example.pizzeriaeft.receiver.MonitorSistema
import com.example.pizzeriaeft.receiver.SistemaEventosReceiver
import com.example.pizzeriaeft.service.PedidoNotificacionService
import com.example.pizzeriaeft.view.AdminMainScreen
import com.example.pizzeriaeft.view.AuthScreen
import com.example.pizzeriaeft.view.ClienteMainScreen
import com.example.pizzeriaeft.view.theme.ObsidianCanvas
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.viewmodel.AuthViewModel

/**
 * Activity principal (`LAUNCHER`) de **PizzeriaApp · Artisan Leña**.
 *
 * Responsabilidades:
 * 1. Gestionar el ciclo de vida completo con trazas explícitas (`TAG = "CicloVida"`).
 * 2. Solicitar en tiempo de ejecución el permiso `POST_NOTIFICATIONS` en Android 13+ (API 33+).
 * 3. Registrar dinámicamente [SistemaEventosReceiver] en `onStart` y liberarlo en `onStop`
 *    usando `ContextCompat.RECEIVER_NOT_EXPORTED` (sin fugas de memoria).
 * 4. Enrutar reactivamente entre [AuthScreen], [AdminMainScreen] y [ClienteMainScreen]
 *    mediante `Crossfade` según `authViewModel.sesionActiva`.
 * 5. Coordinar Intents explícitos hacia [NuevoPedidoActivity] y [SeguimientoPedidosActivity],
 *    Intents implícitos (`ACTION_SEND`, `ACTION_DIAL`) y [PedidoNotificacionService].
 */
class MainActivity : ComponentActivity() {

    private val app: PizzeriaApplication
        get() = application as PizzeriaApplication

    private val authViewModel: AuthViewModel by viewModels { app.viewModelFactory }

    private val sistemaReceiver = SistemaEventosReceiver()
    private var receiverRegistrado = false

    private val solicitarPermisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        Log.d(TAG_CICLO, "MainActivity -> Permiso POST_NOTIFICATIONS concedido=$concedido")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG_CICLO, "MainActivity -> onCreate")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        solicitarPermisoNotificacionesSiCorresponde()

        setContent {
            PizzeriaEftTheme {
                val sesion by authViewModel.sesionActiva.collectAsState()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianCanvas
                ) {
                    Crossfade(
                        targetState = sesion,
                        animationSpec = tween(durationMillis = 260),
                        label = "transicion_sesion_pizzeria"
                    ) { sesionActual ->
                        if (sesionActual == null) {
                            AuthScreen(
                                viewModel = authViewModel,
                                onOtpEmitido = { correo, codigo ->
                                    PedidoNotificacionService.iniciarNotificacionOtp(
                                        context = this@MainActivity,
                                        correo = correo,
                                        codigoOtp = codigo
                                    )
                                }
                            )
                        } else if (sesionActual.cuenta.rol == RolUsuario.PERSONAL) {
                            AdminMainScreen(
                                cuenta = sesionActual.cuenta,
                                viewModelFactory = app.viewModelFactory,
                                onAbrirNuevoPedido = { clienteId, pizzaId ->
                                    abrirNuevoPedido(clienteId, pizzaId)
                                },
                                onAbrirSeguimiento = { abrirSeguimiento() },
                                onSincronizarSistema = {
                                    PedidoNotificacionService.iniciarSincronizacion(
                                        context = this@MainActivity,
                                        origen = "Panel Operativo"
                                    )
                                },
                                onNotificarPedido = { pedido ->
                                    PedidoNotificacionService.iniciarNotificacionPedido(
                                        context = this@MainActivity,
                                        pedido = pedido
                                    )
                                },
                                onNotificarPromocion = { titulo, mensaje ->
                                    PedidoNotificacionService.iniciarNotificacionPromocion(
                                        context = this@MainActivity,
                                        titulo = titulo,
                                        mensaje = mensaje
                                    )
                                },
                                onCompartirPedido = { pedido ->
                                    IntentExtras.compartirTexto(
                                        context = this@MainActivity,
                                        asunto = "Comprobante Pedido #${pedido.codigoCorto}",
                                        contenido = pedido.resumenParaCompartir()
                                    )
                                },
                                onLlamarTelefono = { telefono ->
                                    IntentExtras.llamarContacto(this@MainActivity, telefono)
                                },
                                onCerrarSesion = { authViewModel.cerrarSesion() }
                            )
                        } else {
                            ClienteMainScreen(
                                cuenta = sesionActual.cuenta,
                                viewModelFactory = app.viewModelFactory,
                                onPersonalizarPizza = { clienteId, pizzaId ->
                                    abrirNuevoPedido(clienteId, pizzaId)
                                },
                                onNotificarPedido = { pedido ->
                                    PedidoNotificacionService.iniciarNotificacionPedido(
                                        context = this@MainActivity,
                                        pedido = pedido
                                    )
                                },
                                onCompartirPedido = { pedido ->
                                    IntentExtras.compartirTexto(
                                        context = this@MainActivity,
                                        asunto = "Mi Pedido #${pedido.codigoCorto} · Artisan Leña",
                                        contenido = pedido.resumenParaCompartir()
                                    )
                                },
                                onLlamarTelefono = { telefono ->
                                    IntentExtras.llamarContacto(this@MainActivity, telefono)
                                },
                                onCerrarSesion = { authViewModel.cerrarSesion() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG_CICLO, "MainActivity -> onStart")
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
        Log.d(TAG_CICLO, "MainActivity -> onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG_CICLO, "MainActivity -> onPause")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG_CICLO, "MainActivity -> onStop")
        if (receiverRegistrado) {
            runCatching { unregisterReceiver(sistemaReceiver) }
            receiverRegistrado = false
        }
    }

    override fun onRestart() {
        super.onRestart()
        Log.d(TAG_CICLO, "MainActivity -> onRestart")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG_CICLO, "MainActivity -> onDestroy")
    }

    private fun abrirNuevoPedido(clienteId: String?, pizzaId: Int) {
        val intent = Intent(this, NuevoPedidoActivity::class.java).apply {
            if (!clienteId.isNullOrBlank()) {
                putExtra(IntentExtras.EXTRA_CLIENTE_ID, clienteId)
            }
            if (pizzaId > 0) {
                putExtra(IntentExtras.EXTRA_PIZZA_ID, pizzaId)
            }
        }
        startActivity(intent)
    }

    private fun abrirSeguimiento(filtroEstado: String? = null, codigoPedido: String? = null) {
        val intent = Intent(this, SeguimientoPedidosActivity::class.java).apply {
            if (!filtroEstado.isNullOrBlank()) {
                putExtra(IntentExtras.EXTRA_FILTRO_ESTADO, filtroEstado)
            }
            if (!codigoPedido.isNullOrBlank()) {
                putExtra(IntentExtras.EXTRA_PEDIDO_CODIGO, codigoPedido)
            }
        }
        startActivity(intent)
    }

    private fun solicitarPermisoNotificacionesSiCorresponde() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val estado = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (estado != PackageManager.PERMISSION_GRANTED) {
                solicitarPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        private const val TAG_CICLO = "CicloVida"
    }
}
