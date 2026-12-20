package com.example.pizzeriaeft

import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pizzeriaeft.intent.IntentExtras
import com.example.pizzeriaeft.provider.PedidosContract
import com.example.pizzeriaeft.receiver.MonitorSistema
import com.example.pizzeriaeft.receiver.SistemaEventosReceiver
import com.example.pizzeriaeft.service.PedidoNotificacionService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas instrumentadas Android para verificar la integración real de todos los componentes
 * nativos declarados en `AndroidManifest.xml`:
 * - [com.example.pizzeriaeft.provider.PedidosContentProvider] (CRUD SQLite + tipos MIME + permisos `signature`).
 * - Intent Filters de [NuevoPedidoActivity] (`ACTION_SEND text/plain`) y
 *   [SeguimientoPedidosActivity] (`ACTION_VIEW pizzeria://pedido/{codigo}`).
 * - [SistemaEventosReceiver] registrado en [PizzeriaApplication] recibiendo un broadcast real.
 * - [PedidoNotificacionService] ejecutándose en segundo plano y sincronizando con SQLite.
 */
@RunWith(AndroidJUnit4::class)
class ComponentesAndroidInstrumentedTest {

    @Test
    fun contentProvider_soportaCrudCompletoYTiposMime() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver

        assertEquals(PedidosContract.CONTENT_TYPE, resolver.getType(PedidosContract.CONTENT_URI))
        val uriItemEjemplo = ContentUris.withAppendedId(PedidosContract.CONTENT_URI, 1L)
        assertEquals(PedidosContract.CONTENT_ITEM_TYPE, resolver.getType(uriItemEjemplo))

        val valores = ContentValues().apply {
            put(PedidosContract.PedidoEntry.COLUMN_PEDIDO_ID, "test-prov-001")
            put(PedidosContract.PedidoEntry.COLUMN_CODIGO, "TST999")
            put(PedidosContract.PedidoEntry.COLUMN_CLIENTE_NOMBRE, "Cliente Prueba SQLite")
            put(PedidosContract.PedidoEntry.COLUMN_CLIENTE_CORREO, "sqlite@pizzeria.cl")
            put(PedidosContract.PedidoEntry.COLUMN_ITEMS_DETALLE, "Margherita Verace x1")
            put(PedidosContract.PedidoEntry.COLUMN_MODALIDAD, "Express 25 min")
            put(PedidosContract.PedidoEntry.COLUMN_ESTADO, "En preparación")
            put(PedidosContract.PedidoEntry.COLUMN_REPARTIDOR, "Sin asignar")
            put(PedidosContract.PedidoEntry.COLUMN_DIRECCION, "Av. Providencia 100")
            put(PedidosContract.PedidoEntry.COLUMN_TOTAL, 13980)
        }

        val uriInsertada = resolver.insert(PedidosContract.CONTENT_URI, valores)
        assertNotNull(uriInsertada)

        // Consultar el registro insertado
        val cursor = resolver.query(uriInsertada!!, null, null, null, null)
        assertNotNull(cursor)
        cursor!!.use { c ->
            assertTrue(c.moveToFirst())
            val idxCodigo = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_CODIGO)
            assertEquals("TST999", c.getString(idxCodigo))
        }

        // Actualizar el estado del registro
        val cambios = ContentValues().apply {
            put(PedidosContract.PedidoEntry.COLUMN_ESTADO, "En camino")
        }
        val actualizadas = resolver.update(uriInsertada, cambios, null, null)
        assertEquals(1, actualizadas)

        // Eliminar el registro temporal de prueba
        val eliminadas = resolver.delete(uriInsertada, null, null)
        assertEquals(1, eliminadas)
    }

    @Test
    fun packageManager_resuelveIntentSendHaciaNuevoPedidoActivity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intentSend = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            `package` = context.packageName
            putExtra(Intent.EXTRA_TEXT, "2 pizzas familiares sin aceitunas")
        }
        val destinos = context.packageManager.queryIntentActivities(
            intentSend,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        assertTrue(
            "NuevoPedidoActivity debe responder a ACTION_SEND text/plain",
            destinos.any { it.activityInfo.name.endsWith("NuevoPedidoActivity") }
        )
    }

    @Test
    fun packageManager_resuelveDeepLinkViewHaciaSeguimientoPedidosActivity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intentView = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("pizzeria://pedido/PIZ101")
        ).apply {
            `package` = context.packageName
        }
        val destinos = context.packageManager.queryIntentActivities(
            intentView,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        assertTrue(
            "SeguimientoPedidosActivity debe responder a pizzeria://pedido/PIZ101",
            destinos.any { it.activityInfo.name.endsWith("SeguimientoPedidosActivity") }
        )
    }

    @Test
    fun sistemaEventosReceiver_procesaBroadcastDePedidoActualizado() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val receiver = SistemaEventosReceiver()
        val intentBroadcast = Intent(IntentExtras.ACCION_BROADCAST_PEDIDO_ACTUALIZADO).apply {
            putExtra(IntentExtras.EXTRA_PEDIDO_CODIGO, "PIZ777")
            putExtra(IntentExtras.EXTRA_PEDIDO_ESTADO, "En camino")
        }
        receiver.onReceive(context, intentBroadcast)

        val estado = MonitorSistema.estado.value
        assertTrue(estado.ultimoMensajeSistema.contains("PIZ777"))
        assertTrue(estado.ultimoMensajeSistema.contains("En camino"))
    }

    @Test
    fun broadcastReal_esCapturadoPorReceiverRegistradoEnApplication() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intentBroadcast = Intent(IntentExtras.ACCION_BROADCAST_PEDIDO_ACTUALIZADO).apply {
            setPackage(context.packageName)
            putExtra(IntentExtras.EXTRA_PEDIDO_CODIGO, "PIZ888")
            putExtra(IntentExtras.EXTRA_PEDIDO_ESTADO, "Entregado")
        }
        context.sendBroadcast(intentBroadcast)

        val recibido = esperarCondicion(timeoutMs = 3_000L) {
            val msg = MonitorSistema.estado.value.ultimoMensajeSistema
            msg.contains("PIZ888") && msg.contains("Entregado")
        }
        assertTrue("El BroadcastReceiver registrado en Application debe capturar el broadcast", recibido)
    }

    @Test
    fun pedidoNotificacionService_sincronizaPedidosYActualizaMonitor() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        PedidoNotificacionService.iniciarSincronizacion(
            context = context,
            origen = "PruebaService"
        )

        val completado = esperarCondicion(timeoutMs = 5_000L) {
            val estado = MonitorSistema.estado.value
            !estado.servicioEnEjecucion && estado.ultimoMensajeServicio.contains("PruebaService")
        }
        assertTrue(
            "PedidoNotificacionService debe completar la sincronización en segundo plano",
            completado
        )
    }

    private fun esperarCondicion(timeoutMs: Long, condicion: () -> Boolean): Boolean {
        val limite = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < limite) {
            if (condicion()) return true
            Thread.sleep(120L)
        }
        return condicion()
    }
}
