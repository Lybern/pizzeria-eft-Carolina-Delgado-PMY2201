package com.example.pizzeriaeft.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.repository.OrdenPedido
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.DialogoConfirmacionEliminar
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.PedidoExpandibleCard
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceHighest
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.PedidosViewModel

/**
 * Pantalla de Gestión Integral de Pedidos, Repartidores y Filtros Avanzados para Personal Autorizado.
 *
 * Permite filtrar simultáneamente por texto, estado y modalidad de entrega, ordenar por 4 criterios,
 * avanzar etapas, asignar repartidor (más cercano o manual), editar preferencias, fusionar con `+`,
 * cancelar y eliminar registros.
 */
@Composable
fun PedidosGestionScreen(
    viewModel: PedidosViewModel,
    onNuevoPedido: () -> Unit,
    onPedidoNotificable: (Pedido) -> Unit,
    onCompartirPedido: (Pedido) -> Unit,
    onLlamarTelefono: (String) -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val pedidos by viewModel.pedidosFiltrados.collectAsState()
    val repartidores by viewModel.repartidores.collectAsState()

    var pedidoParaRepartidor by remember { mutableStateOf<Pedido?>(null) }
    var pedidoParaEditar by remember { mutableStateOf<Pedido?>(null) }
    var pedidoAEliminar by remember { mutableStateOf<Pedido?>(null) }

    // Diálogo de asignación de repartidor (automático más cercano o manual)
    pedidoParaRepartidor?.let { ped ->
        val disponibles = repartidores.filter { it.disponible }
        AlertDialog(
            onDismissRequest = { pedidoParaRepartidor = null },
            containerColor = SurfaceHigh,
            title = { Text("Asignar Repartidor · #${ped.codigoCorto}", style = MaterialTheme.typography.titleLarge, color = WarmFlour) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.asignarRepartidor(ped.id, null, onPedidoNotificable)
                            pedidoParaRepartidor = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Asignación Automática (más cercano)")
                    }
                    if (disponibles.isEmpty()) {
                        Text("No hay repartidores disponibles ahora.", style = MaterialTheme.typography.bodySmall, color = GoldenAmber)
                    } else {
                        Text("O elige manualmente:", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                        disponibles.forEach { rep ->
                            OutlinedButton(
                                onClick = {
                                    viewModel.asignarRepartidor(ped.id, rep.id, onPedidoNotificable)
                                    pedidoParaRepartidor = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("${rep.nombre} · ${rep.zona} (${rep.distanciaKm} km)", color = WildBasilLight)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pedidoParaRepartidor = null }) { Text("Cerrar", color = GoldenAmber) }
            }
        )
    }

    // Diálogo de edición rápida de entrega y preferencias
    pedidoParaEditar?.let { ped ->
        var modEdit by remember(ped.id) { mutableStateOf(ped.modalidadEntrega) }
        var dirEdit by remember(ped.id) { mutableStateOf(ped.direccionEntrega) }
        var prefEdit by remember(ped.id) { mutableStateOf(ped.preferenciasEntrega) }

        AlertDialog(
            onDismissRequest = { pedidoParaEditar = null },
            containerColor = SurfaceHigh,
            title = { Text("Editar Pedido #${ped.codigoCorto}", style = MaterialTheme.typography.titleLarge, color = WarmFlour) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModalidadEntrega.entries.forEach { mod ->
                            FilterChip(
                                selected = modEdit == mod,
                                onClick = { modEdit = mod },
                                label = { Text(mod.etiqueta, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (modEdit == ModalidadEntrega.EXPRESS) {
                        OutlinedTextField(
                            value = dirEdit,
                            onValueChange = { dirEdit = it },
                            label = { Text("Dirección de entrega") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = prefEdit,
                        onValueChange = { prefEdit = it },
                        label = { Text("Preferencias de entrega") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.actualizarPreferenciasPedido(ped.id, modEdit, dirEdit, prefEdit)
                        pedidoParaEditar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { pedidoParaEditar = null }) { Text("Cancelar", color = GoldenAmber) }
            }
        )
    }

    pedidoAEliminar?.let { ped ->
        DialogoConfirmacionEliminar(
            titulo = "Eliminar pedido #${ped.codigoCorto}",
            mensaje = "Esta acción eliminará el registro de ${ped.cliente.nombre} de forma permanente.",
            onConfirmar = {
                viewModel.eliminarPedido(ped.id)
                pedidoAEliminar = null
            },
            onCancelar = { pedidoAEliminar = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_pedidos") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pedidos & Entregas", style = MaterialTheme.typography.headlineSmall, color = WarmFlour)
                    Text("${pedidos.size} pedido(s) mostrados", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = onNuevoPedido,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nuevo")
                }
            }
        }

        item(key = "feedback_pedidos") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicadorProgresoCard(visible = estado.cargando, mensaje = estado.mensajeCarga)
                AvisoEstadoAnimado(mensaje = estado.mensajeEstado, esError = estado.esError, onCerrar = viewModel::limpiarMensaje)
            }
        }

        item(key = "filtros_avanzados_pedidos") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = estado.consulta,
                    onValueChange = viewModel::onConsultaChange,
                    placeholder = { Text("Buscar por código, cliente, pizza, dirección o repartidor...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = estado.estadoFiltro == null, onClick = { viewModel.onEstadoFiltroChange(null) }, label = { Text("Todos") })
                    EstadoPedido.entries.forEach { est ->
                        FilterChip(
                            selected = estado.estadoFiltro == est,
                            onClick = { viewModel.onEstadoFiltroChange(est) },
                            label = { Text(est.etiqueta) }
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = estado.modalidadFiltro == null, onClick = { viewModel.onModalidadFiltroChange(null) }, label = { Text("Todas entregas") })
                    ModalidadEntrega.entries.forEach { mod ->
                        FilterChip(selected = estado.modalidadFiltro == mod, onClick = { viewModel.onModalidadFiltroChange(mod) }, label = { Text(mod.etiqueta) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Orden:", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                    OrdenPedido.entries.forEach { ord ->
                        val activo = estado.orden == ord
                        Box(
                            modifier = Modifier
                                .background(if (activo) EmberPrimary else SurfaceHighest, RoundedCornerShape(50))
                                .clickable { viewModel.onOrdenChange(ord) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(ord.etiqueta, style = MaterialTheme.typography.labelSmall, color = if (activo) Color.White else WarmFlour)
                        }
                    }
                }
            }
        }

        if (pedidos.isEmpty()) {
            item(key = "sin_pedidos") {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SurfaceContainer)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No hay pedidos que coincidan con los filtros.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = viewModel::limpiarFiltros) { Text("Limpiar filtros") }
                    }
                }
            }
        } else {
            items(pedidos, key = { it.id }) { pedido ->
                PedidoExpandibleCard(
                    pedido = pedido,
                    modoPersonal = true,
                    destacado = estado.codigoDestacado?.equals(pedido.codigoCorto, ignoreCase = true) == true,
                    onAvanzarEstado = { viewModel.avanzarEstado(pedido.id, onActualizado = onPedidoNotificable) },
                    onAsignarRepartidor = { pedidoParaRepartidor = pedido },
                    onEditarDetalles = { pedidoParaEditar = pedido },
                    onFusionarPedido = { viewModel.fusionarConOtroPedidoActivo(pedido.id) },
                    onCancelarPedido = { viewModel.cancelarPedido(pedido.id, onActualizado = onPedidoNotificable) },
                    onEliminarPedido = { pedidoAEliminar = pedido },
                    onCompartir = { onCompartirPedido(pedido) },
                    onLlamar = { onLlamarTelefono(pedido.cliente.telefono) }
                )
            }
        }
    }
}
