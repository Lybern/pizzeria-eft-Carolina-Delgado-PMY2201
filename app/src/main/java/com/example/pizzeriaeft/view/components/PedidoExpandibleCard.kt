package com.example.pizzeriaeft.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.util.FormatoFecha
import com.example.pizzeriaeft.util.clp
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.OutlineSubtle
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceLow
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilLight

/**
 * Tarjeta interactiva y expandible de pedido reutilizable en Panel Operativo,
 * Portal Cliente y `SeguimientoPedidosActivity`.
 *
 * Incluye barra de progreso animada (`animateFloatAsState`), detalle desplegable
 * (`AnimatedVisibility`), línea de tiempo de eventos y menú contextual `DropdownMenu`.
 */
@Composable
fun PedidoExpandibleCard(
    pedido: Pedido,
    modoPersonal: Boolean,
    destacado: Boolean = false,
    onAvanzarEstado: (() -> Unit)? = null,
    onAsignarRepartidor: (() -> Unit)? = null,
    onEditarDetalles: (() -> Unit)? = null,
    onFusionarPedido: (() -> Unit)? = null,
    onCancelarPedido: (() -> Unit)? = null,
    onEliminarPedido: (() -> Unit)? = null,
    onCompartir: () -> Unit,
    onLlamar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandido by rememberSaveable(pedido.id) { mutableStateOf(destacado) }
    var menuContextual by remember { mutableStateOf(false) }

    val progresoAnimado by animateFloatAsState(
        targetValue = pedido.progreso,
        animationSpec = tween(durationMillis = 380),
        label = "progreso_pedido_${pedido.codigoCorto}"
    )
    val (fondoEstado, textoEstado) = coloresEstadoPedido(pedido.estado)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (destacado) 2.dp else 1.dp,
                color = if (destacado) EmberPrimary else HairlineGlass,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { expandido = !expandido },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Pedido #${pedido.codigoCorto}",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmFlour
                        )
                        StitchPillBadge(
                            texto = pedido.estado.etiqueta,
                            fondo = fondoEstado,
                            colorTexto = textoEstado
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${pedido.cliente.nombre} · ${pedido.modalidadEntrega.etiqueta}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pedido.total.clp(),
                        style = MaterialTheme.typography.titleMedium,
                        color = EmberPrimary
                    )
                    Box {
                        IconButton(onClick = { menuContextual = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Opciones del pedido",
                                tint = WarmFlour
                            )
                        }
                        DropdownMenu(
                            expanded = menuContextual,
                            onDismissRequest = { menuContextual = false },
                            containerColor = SurfaceHigh
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (expandido) "Ocultar detalle" else "Ver detalle e historial") },
                                onClick = {
                                    menuContextual = false
                                    expandido = !expandido
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Compartir comprobante") },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    menuContextual = false
                                    onCompartir()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Llamar contacto") },
                                leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    menuContextual = false
                                    onLlamar()
                                }
                            )
                            if (modoPersonal && pedido.estado.esActivo && onEditarDetalles != null) {
                                DropdownMenuItem(
                                    text = { Text("Editar entrega / notas") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        menuContextual = false
                                        onEditarDetalles()
                                    }
                                )
                            }
                            if (modoPersonal && pedido.estado.esActivo && onAsignarRepartidor != null) {
                                DropdownMenuItem(
                                    text = { Text("Asignar / cambiar repartidor") },
                                    onClick = {
                                        menuContextual = false
                                        onAsignarRepartidor()
                                    }
                                )
                            }
                            if (modoPersonal && pedido.estado.esActivo && onFusionarPedido != null) {
                                DropdownMenuItem(
                                    text = { Text("Fusionar con otro activo (+)") },
                                    onClick = {
                                        menuContextual = false
                                        onFusionarPedido()
                                    }
                                )
                            }
                            if (pedido.estado.puedeCancelar && onCancelarPedido != null) {
                                DropdownMenuItem(
                                    text = { Text("Cancelar pedido", color = GoldenAmber) },
                                    onClick = {
                                        menuContextual = false
                                        onCancelarPedido()
                                    }
                                )
                            }
                            if (modoPersonal && onEliminarPedido != null) {
                                HorizontalDivider(color = OutlineSubtle)
                                DropdownMenuItem(
                                    text = { Text("Eliminar pedido", color = ErrorLight) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorLight, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        menuContextual = false
                                        onEliminarPedido()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progresoAnimado },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = textoEstado,
                trackColor = SurfaceLow
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = pedido.repartidor?.let { "Repartidor: ${it.nombre} (${it.vehiculo})" }
                        ?: "Repartidor: Pendiente de asignación",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pedido.repartidor != null) WildBasilLight else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (expandido) "Ocultar ▲" else "Detalle ▼",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldenAmber
                )
            }

            AnimatedVisibility(
                visible = expandido,
                enter = fadeIn(tween(260)) + expandVertically(),
                exit = fadeOut(tween(220)) + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = OutlineSubtle)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("DETALLE DEL PEDIDO (${pedido.cantidadTotalPizzas} u.)", style = MaterialTheme.typography.labelMedium, color = GoldenAmber)
                    Spacer(modifier = Modifier.height(4.dp))
                    pedido.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "• ${item.resumenLinea()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmFlour,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.subtotalItem.clp(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = WarmFlour
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Dirección: ${pedido.direccionEntrega}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (pedido.preferenciasEntrega.isNotBlank()) {
                        Text("Preferencias: ${pedido.preferenciasEntrega}", style = MaterialTheme.typography.bodySmall, color = GoldenAmber)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtotal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(pedido.subtotalItems.clp(), style = MaterialTheme.typography.bodySmall, color = WarmFlour)
                    }
                    if (pedido.totalDescuentos > 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Descuentos (temporada/promo/vol.)", style = MaterialTheme.typography.bodySmall, color = WildBasilLight)
                            Text("-${pedido.totalDescuentos.clp()}", style = MaterialTheme.typography.bodySmall, color = WildBasilLight)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("IVA (19%) + Envío (${if (pedido.costoEnvio == 0) "Gratis" else pedido.costoEnvio.clp()})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${pedido.iva.clp()} / ${pedido.costoEnvio.clp()}", style = MaterialTheme.typography.bodySmall, color = WarmFlour)
                    }

                    if (pedido.historialEventos.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = OutlineSubtle)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("HISTORIAL EN TIEMPO REAL", style = MaterialTheme.typography.labelMedium, color = GoldenAmber)
                        Spacer(modifier = Modifier.height(4.dp))
                        pedido.historialEventos.reversed().forEach { ev ->
                            Text(
                                text = "• [${FormatoFecha.hora(ev.timestampEpochMs)}] ${ev.estado.etiqueta}: ${ev.descripcion} (${ev.actor})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }

                    if (modoPersonal && pedido.estado.puedeAvanzar && onAvanzarEstado != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onAvanzarEstado,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                            ) {
                                Text(
                                    text = "Avanzar a ${pedido.estado.siguiente()?.etiqueta} →",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (pedido.repartidor == null && onAsignarRepartidor != null) {
                                OutlinedButton(
                                    onClick = onAsignarRepartidor,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Repartidor", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
