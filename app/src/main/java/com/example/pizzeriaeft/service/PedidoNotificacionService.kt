package com.example.pizzeriaeft.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pizzeriaeft.R
import com.example.pizzeriaeft.intent.IntentExtras
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.TipoNotificacion
import com.example.pizzeriaeft.provider.PedidosContract
import com.example.pizzeriaeft.provider.PedidosDatabaseHelper
import com.example.pizzeriaeft.receiver.MonitorSistema
import com.example.pizzeriaeft.repository.NotificacionRepositoryLocal
import com.example.pizzeriaeft.repository.PedidoRepositoryLocal
import com.example.pizzeriaeft.util.clp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Servicio en segundo plano (`Foreground / Started dataSync Service`) encargado de:
 * 1. Emitir notificaciones automáticas del sistema cuando se crea o actualiza un pedido.
 * 2. Disparar un **recordatorio automático de entrega próxima** cuando un pedido pasa a
 *    *En camino* (ejecutado en corrutina en segundo plano incluso con la app minimizada).
 * 3. Enviar **alertas automáticas de promociones especiales** y códigos OTP de recuperación.
 * 4. Sincronizar pedidos con el respaldo SQLite de `PedidosContentProvider` sin bloquear la UI.
 */
class PedidoNotificacionService : Service() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(serviceJob + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        asegurarCanalesNotificacion(this)
        Log.d(TAG, "onCreate: PedidoNotificacionService listo")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val accion = intent?.action ?: IntentExtras.ACCION_SINCRONIZAR_PEDIDOS
        Log.d(TAG, "onStartCommand: accion=$accion, startId=$startId")

        when (accion) {
            IntentExtras.ACCION_NOTIFICAR_PEDIDO -> procesarNotificacionPedido(intent, startId)
            IntentExtras.ACCION_NOTIFICAR_PROMOCION -> procesarNotificacionPromocion(intent, startId)
            IntentExtras.ACCION_NOTIFICAR_OTP -> procesarNotificacionOtp(intent, startId)
            else -> procesarSincronizacion(intent, startId)
        }
        return START_NOT_STICKY
    }

    private fun procesarNotificacionPedido(intent: Intent?, startId: Int) {
        val codigo = intent?.getStringExtra(IntentExtras.EXTRA_PEDIDO_CODIGO) ?: "N/A"
        val cliente = intent?.getStringExtra(IntentExtras.EXTRA_PEDIDO_CLIENTE) ?: "Cliente"
        val correo = intent?.getStringExtra(IntentExtras.EXTRA_PEDIDO_CORREO)
        val estado = intent?.getStringExtra(IntentExtras.EXTRA_PEDIDO_ESTADO) ?: "Actualizado"
        val total = intent?.getStringExtra(IntentExtras.EXTRA_PEDIDO_TOTAL) ?: ""
        val direccion = intent?.getStringExtra(IntentExtras.EXTRA_PEDIDO_DIRECCION) ?: ""
        val repartidor = intent?.getStringExtra(IntentExtras.EXTRA_PEDIDO_REPARTIDOR) ?: ""
        val esEnCamino = intent?.getBooleanExtra(IntentExtras.EXTRA_ES_EN_CAMINO, false) ?: false

        promoverAForegroundSeguro(
            titulo = "Procesando alerta de pedido #$codigo",
            contenido = "Notificando estado ($estado) a $cliente..."
        )

        serviceScope.launch {
            try {
                MonitorSistema.registrarEstadoServicio(
                    enEjecucion = true,
                    mensaje = "Enviando alerta automática para pedido #$codigo ($estado)..."
                )
                delay(900L)

                val titulo = "Pedido #$codigo · $estado"
                val detalle = buildString {
                    append("Hola $cliente, tu pedido de Artisan Leña ahora está: $estado.")
                    if (repartidor.isNotBlank()) append(" Repartidor: $repartidor.")
                    if (total.isNotBlank()) append(" Total: $total.")
                }

                publicarNotificacion(
                    channelId = CHANNEL_PEDIDOS_ID,
                    notificationId = codigo.hashCode(),
                    titulo = titulo,
                    contenido = detalle,
                    codigoPedido = codigo
                )

                val broadcast = Intent(IntentExtras.ACCION_BROADCAST_PEDIDO_ACTUALIZADO).apply {
                    setPackage(packageName)
                    putExtra(IntentExtras.EXTRA_PEDIDO_CODIGO, codigo)
                    putExtra(IntentExtras.EXTRA_PEDIDO_ESTADO, estado)
                }
                sendBroadcast(broadcast)

                // Recordatorio automático programado cuando el pedido sale a reparto
                if (esEnCamino) {
                    MonitorSistema.registrarEstadoServicio(
                        enEjecucion = true,
                        mensaje = "Recordatorio automático programado para pedido #$codigo (entrega próxima)..."
                    )
                    delay(4500L)
                    val tituloRecordatorio = "Recordatorio: Pedido #$codigo próximo a entregarse"
                    val textoRecordatorio = buildString {
                        append("¡Prepárate $cliente! ")
                        if (repartidor.isNotBlank()) append("$repartidor está llegando") else append("Tu repartidor está llegando")
                        if (direccion.isNotBlank()) append(" a $direccion.") else append(" a tu dirección.")
                    }
                    publicarNotificacion(
                        channelId = CHANNEL_PEDIDOS_ID,
                        notificationId = (codigo + "_REMINDER").hashCode(),
                        titulo = tituloRecordatorio,
                        contenido = textoRecordatorio,
                        codigoPedido = codigo
                    )
                    NotificacionRepositoryLocal.registrar(
                        destinatarioCorreo = correo,
                        titulo = tituloRecordatorio,
                        mensaje = textoRecordatorio,
                        tipo = TipoNotificacion.RECORDATORIO_ENTREGA,
                        codigoPedido = codigo
                    )
                    MonitorSistema.registrarEstadoServicio(
                        enEjecucion = false,
                        mensaje = "Recordatorio de entrega enviado automáticamente para #$codigo."
                    )
                } else {
                    MonitorSistema.registrarEstadoServicio(
                        enEjecucion = false,
                        mensaje = "Notificación enviada: Pedido #$codigo ($estado) a $cliente."
                    )
                }
            } finally {
                finalizarForegroundYDetener(startId)
            }
        }
    }

    private fun procesarNotificacionPromocion(intent: Intent?, startId: Int) {
        val titulo = intent?.getStringExtra(IntentExtras.EXTRA_PROMO_TITULO)
            ?: "Promoción Artisan Leña"
        val mensaje = intent?.getStringExtra(IntentExtras.EXTRA_PROMO_MENSAJE)
            ?: "15% DCTO automático en pizzas a la leña durante la temporada vigente."

        promoverAForegroundSeguro(
            titulo = "Enviando promoción automática",
            contenido = titulo
        )
        serviceScope.launch {
            try {
                MonitorSistema.registrarEstadoServicio(
                    enEjecucion = true,
                    mensaje = "Difundiendo promoción automática a clientes..."
                )
                delay(800L)
                publicarNotificacion(
                    channelId = CHANNEL_PROMOS_ID,
                    notificationId = NOTIF_ID_PROMO,
                    titulo = titulo,
                    contenido = mensaje,
                    codigoPedido = null
                )
                MonitorSistema.registrarEstadoServicio(
                    enEjecucion = false,
                    mensaje = "Promoción automática publicada: $titulo"
                )
            } finally {
                finalizarForegroundYDetener(startId)
            }
        }
    }

    private fun procesarNotificacionOtp(intent: Intent?, startId: Int) {
        val correo = intent?.getStringExtra(IntentExtras.EXTRA_OTP_CORREO) ?: "tu cuenta"
        val codigo = intent?.getStringExtra(IntentExtras.EXTRA_OTP_CODIGO) ?: "000000"

        promoverAForegroundSeguro(
            titulo = "Generando código seguro",
            contenido = "Enviando código temporal de recuperación..."
        )
        serviceScope.launch {
            try {
                delay(500L)
                publicarNotificacion(
                    channelId = CHANNEL_PROMOS_ID,
                    notificationId = NOTIF_ID_OTP,
                    titulo = "Código de recuperación: $codigo",
                    contenido = "Usa el código $codigo para restablecer la contraseña de $correo (válido 10 min).",
                    codigoPedido = null
                )
                MonitorSistema.registrarEstadoServicio(
                    enEjecucion = false,
                    mensaje = "Código OTP de recuperación emitido para $correo."
                )
            } finally {
                finalizarForegroundYDetener(startId)
            }
        }
    }

    private fun procesarSincronizacion(intent: Intent?, startId: Int) {
        val origen = intent?.getStringExtra(IntentExtras.EXTRA_ORIGEN_SYNC) ?: "Manual"
        promoverAForegroundSeguro(
            titulo = "Sincronizando pedidos Artisan Leña",
            contenido = "Origen: $origen · Actualizando SQLite..."
        )
        serviceScope.launch {
            try {
                MonitorSistema.registrarEstadoServicio(
                    enEjecucion = true,
                    mensaje = "Sincronizando pedidos en segundo plano ($origen)..."
                )
                delay(1200L)
                val pedidosActuales = PedidoRepositoryLocal.obtenerTodos()
                PedidosDatabaseHelper(applicationContext).sincronizarDesdeLista(pedidosActuales)
                contentResolver.notifyChange(PedidosContract.CONTENT_URI, null)

                val resumen = "Sincronización completada ($origen): ${pedidosActuales.size} pedido(s) en SQLite."
                publicarNotificacion(
                    channelId = CHANNEL_PROMOS_ID,
                    notificationId = NOTIF_ID_SYNC,
                    titulo = "PizzeriaApp sincronizada",
                    contenido = resumen,
                    codigoPedido = pedidosActuales.firstOrNull()?.codigoCorto
                )
                MonitorSistema.registrarEstadoServicio(
                    enEjecucion = false,
                    mensaje = resumen
                )
            } finally {
                finalizarForegroundYDetener(startId)
            }
        }
    }

    private fun promoverAForegroundSeguro(titulo: String, contenido: String) {
        val notif = construirNotificacion(CHANNEL_PEDIDOS_ID, titulo, contenido, null)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID_FOREGROUND,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIF_ID_FOREGROUND, notif)
            }
        }.onFailure { error ->
            Log.w(TAG, "Ejecutando como Started Service estándar: ${error.message}")
        }
    }

    private fun publicarNotificacion(
        channelId: String,
        notificationId: Int,
        titulo: String,
        contenido: String,
        codigoPedido: String?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permitido = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!permitido) {
                Log.w(TAG, "Sin permiso POST_NOTIFICATIONS; alerta registrada solo en bandeja y Logcat.")
                return
            }
        }
        val notificacion = construirNotificacion(channelId, titulo, contenido, codigoPedido)
        runCatching {
            NotificationManagerCompat.from(this).notify(notificationId, notificacion)
        }.onFailure { error ->
            Log.w(TAG, "Error publicando notificación del sistema: ${error.message}")
        }
    }

    private fun construirNotificacion(
        channelId: String,
        titulo: String,
        contenido: String,
        codigoPedido: String?
    ): Notification {
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_logo_pizzeria)
            .setContentTitle(titulo)
            .setContentText(contenido)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contenido))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (!codigoPedido.isNullOrBlank()) {
            val intentEnlace = Intent(
                Intent.ACTION_VIEW,
                IntentExtras.construirUriPedido(codigoPedido)
            ).apply {
                setPackage(packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                this,
                codigoPedido.hashCode(),
                intentEnlace,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setContentIntent(pendingIntent)
        }
        return builder.build()
    }

    private fun finalizarForegroundYDetener(startId: Int) {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf(startId)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        Log.d(TAG, "onDestroy: PedidoNotificacionService detenido y corrutinas liberadas")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val TAG = "PedidoService"
        const val CHANNEL_PEDIDOS_ID = "canal_pedidos_pizzeria"
        const val CHANNEL_PROMOS_ID = "canal_promociones_pizzeria"

        private const val NOTIF_ID_FOREGROUND = 2001
        private const val NOTIF_ID_SYNC = 2002
        private const val NOTIF_ID_PROMO = 2003
        private const val NOTIF_ID_OTP = 2004

        /** Crea los canales de notificación requeridos desde Android 8.0 (API 26+). */
        fun asegurarCanalesNotificacion(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val canalPedidos = NotificationChannel(
                CHANNEL_PEDIDOS_ID,
                "Pedidos y Entregas en Vivo",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas de estado del pedido y recordatorios automáticos de entrega próxima."
            }
            val canalPromos = NotificationChannel(
                CHANNEL_PROMOS_ID,
                "Promociones y Seguridad",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Promociones especiales automáticas, sincronización y códigos de recuperación."
            }
            manager.createNotificationChannel(canalPedidos)
            manager.createNotificationChannel(canalPromos)
        }

        fun iniciarNotificacionPedido(context: Context, pedido: Pedido) {
            val intent = Intent(context, PedidoNotificacionService::class.java).apply {
                action = IntentExtras.ACCION_NOTIFICAR_PEDIDO
                putExtra(IntentExtras.EXTRA_PEDIDO_CODIGO, pedido.codigoCorto)
                putExtra(IntentExtras.EXTRA_PEDIDO_CLIENTE, pedido.cliente.nombre)
                putExtra(IntentExtras.EXTRA_PEDIDO_CORREO, pedido.cliente.correo)
                putExtra(IntentExtras.EXTRA_PEDIDO_ESTADO, pedido.estado.etiqueta)
                putExtra(IntentExtras.EXTRA_PEDIDO_TOTAL, pedido.total.clp())
                putExtra(IntentExtras.EXTRA_PEDIDO_DIRECCION, pedido.direccionEntrega)
                putExtra(IntentExtras.EXTRA_PEDIDO_REPARTIDOR, pedido.repartidor?.nombre ?: "")
                putExtra(IntentExtras.EXTRA_ES_EN_CAMINO, pedido.estado == EstadoPedido.EN_CAMINO)
            }
            iniciarServicioSeguro(context, intent)
        }

        fun iniciarNotificacionPromocion(context: Context, titulo: String, mensaje: String) {
            val intent = Intent(context, PedidoNotificacionService::class.java).apply {
                action = IntentExtras.ACCION_NOTIFICAR_PROMOCION
                putExtra(IntentExtras.EXTRA_PROMO_TITULO, titulo)
                putExtra(IntentExtras.EXTRA_PROMO_MENSAJE, mensaje)
            }
            iniciarServicioSeguro(context, intent)
        }

        fun iniciarNotificacionOtp(context: Context, correo: String, codigoOtp: String) {
            val intent = Intent(context, PedidoNotificacionService::class.java).apply {
                action = IntentExtras.ACCION_NOTIFICAR_OTP
                putExtra(IntentExtras.EXTRA_OTP_CORREO, correo)
                putExtra(IntentExtras.EXTRA_OTP_CODIGO, codigoOtp)
            }
            iniciarServicioSeguro(context, intent)
        }

        fun iniciarSincronizacion(context: Context, origen: String = "Manual") {
            val intent = Intent(context, PedidoNotificacionService::class.java).apply {
                action = IntentExtras.ACCION_SINCRONIZAR_PEDIDOS
                putExtra(IntentExtras.EXTRA_ORIGEN_SYNC, origen)
            }
            iniciarServicioSeguro(context, intent)
        }

        private fun iniciarServicioSeguro(context: Context, intent: Intent) {
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure {
                runCatching {
                    context.startService(intent)
                }.onFailure { error ->
                    Log.w(TAG, "No fue posible iniciar PedidoNotificacionService: ${error.message}")
                }
            }
        }
    }
}
