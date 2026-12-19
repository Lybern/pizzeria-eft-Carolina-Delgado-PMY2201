package com.example.pizzeriaeft.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.model.ResumenPizzeria
import com.example.pizzeriaeft.receiver.EstadoSistemaUi
import com.example.pizzeriaeft.util.FormatoFecha
import com.example.pizzeriaeft.util.clp
import com.example.pizzeriaeft.view.components.AnimacionHornoLottie
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.BannerSistemaCard
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.StitchPillBadge
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.ErrorSoftSurface
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilBg
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.DashboardViewModel

/**
 * Panel principal operativo para Personal Autorizado.
 * Muestra métricas reactivas en tiempo real, animación Lottie, alertas de stock bajo,
 * monitor de `BroadcastReceiver`/`Service` y accesos explícitos hacia Activities secundarias.
 */
@Composable
fun AdminDashboardScreen(
    nombreOperador: String,
    dashboardViewModel: DashboardViewModel,
    estadoSistema: EstadoSistemaUi,
    onAbrirNuevoPedido: () -> Unit,
    onAbrirSeguimiento: () -> Unit,
    onSincronizarSistema: () -> Unit,
    onEmitirPromocionService: (titulo: String, mensaje: String) -> Unit,
    onIrInventario: () -> Unit
) {
    val resumen by dashboardViewModel.resumen.collectAsState()
    val estadoUi by dashboardViewModel.estadoUi.collectAsState()
    val insumosCriticos by dashboardViewModel.insumosCriticos.collectAsState()
    val notificaciones by dashboardViewModel.notificaciones.collectAsState()

    var entradaVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entradaVisible = true }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hero_dashboard") {
            AnimatedVisibility(
                visible = entradaVisible,
                enter = fadeIn(tween(340)) + slideInVertically(tween(340)) { -28 }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineGlass, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimacionHornoLottie(modifier = Modifier.size(72.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            StitchPillBadge(texto = "PANEL OPERATIVO EN VIVO", colorTexto = GoldenAmber)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Hola, ${nombreOperador.substringBefore(" ")}", style = MaterialTheme.typography.headlineSmall, color = WarmFlour)
                            Text(
                                text = "Último cliente: ${resumen.ultimoClienteNombre} · Último #${resumen.ultimoPedidoCodigo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item(key = "feedback_dashboard") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicadorProgresoCard(visible = estadoUi.cargando, mensaje = estadoUi.mensajeCarga)
                AvisoEstadoAnimado(
                    mensaje = estadoUi.mensajeEstado,
                    esError = estadoUi.esError,
                    onCerrar = dashboardViewModel::limpiarMensaje
                )
            }
        }

        item(key = "kpis_dashboard") {
            TarjetasKpiResumen(resumen)
        }

        item(key = "acciones_rapidas") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAbrirNuevoPedido,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nuevo Pedido", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onAbrirSeguimiento,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Seguimiento / SQL", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = { dashboardViewModel.emitirPromocionAutomatica(onEmitirPromocionService) },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = GoldenAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Disparar Alerta Automática de Promoción", color = GoldenAmber, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item(key = "banner_sistema") {
            BannerSistemaCard(estado = estadoSistema, onSincronizar = onSincronizarSistema)
        }

        if (insumosCriticos.isNotEmpty()) {
            item(key = "alerta_stock") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ErrorLight.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ErrorSoftSurface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alerta de Inventario (${insumosCriticos.size})", style = MaterialTheme.typography.titleSmall, color = ErrorLight)
                            Text(
                                text = insumosCriticos.joinToString { "${it.nombre}: ${it.cantidad} u." },
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmFlour
                            )
                        }
                        OutlinedButton(onClick = onIrInventario, shape = RoundedCornerShape(10.dp)) {
                            Text("Reponer", style = MaterialTheme.typography.labelSmall, color = ErrorLight)
                        }
                    }
                }
            }
        }

        item(key = "titulo_notif_recientes") {
            Text(
                text = "NOTIFICACIONES AUTOMÁTICAS RECIENTES (${notificaciones.size})",
                style = MaterialTheme.typography.labelMedium,
                color = GoldenAmber
            )
        }

        items(notificaciones.take(5), key = { it.id }) { notif ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, HairlineGlass, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = if (notif.leida) SurfaceContainer else SurfaceHigh)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(notif.titulo, style = MaterialTheme.typography.titleSmall, color = WarmFlour, modifier = Modifier.weight(1f))
                        Text(FormatoFecha.hora(notif.timestampEpochMs), style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(notif.mensaje, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TarjetasKpiResumen(resumen: ResumenPizzeria) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMiniCard("Pedidos Totales", "${resumen.totalPedidos}", "${resumen.pedidosEnPreparacion} prep · ${resumen.pedidosEnCamino} ruta", EmberPrimary, Modifier.weight(1f))
            KpiMiniCard("Ventas Acumuladas", resumen.ventasTotales.clp(), "${resumen.pedidosEntregados} entregados", WildBasilLight, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMiniCard("Clientes", "${resumen.totalClientes}", "${resumen.clientesVip} clientes VIP", GoldenAmber, Modifier.weight(1f))
            KpiMiniCard("Repartidores", "${resumen.repartidoresDisponibles}/${resumen.totalRepartidores}", "Disponibles ahora", WildBasilLight, Modifier.weight(1f))
        }
    }
}

@Composable
private fun KpiMiniCard(
    titulo: String,
    valor: String,
    detalle: String,
    acento: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.border(1.dp, acento.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(titulo.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = acento)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = WarmFlour.copy(alpha = 0.85f))
        }
    }
}
