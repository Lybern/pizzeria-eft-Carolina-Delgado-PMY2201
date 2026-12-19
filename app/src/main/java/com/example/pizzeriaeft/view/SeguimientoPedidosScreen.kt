package com.example.pizzeriaeft.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.provider.PedidosContract
import com.example.pizzeriaeft.provider.PedidosDatabaseHelper
import com.example.pizzeriaeft.receiver.EstadoSistemaUi
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.BannerSistemaCard
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.PedidoExpandibleCard
import com.example.pizzeriaeft.view.components.StitchPillBadge
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.ObsidianCanvas
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceLow
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.PedidosUiState
import com.example.pizzeriaeft.viewmodel.PedidosViewModel

/**
 * Pantalla de seguimiento en vivo alojada por `SeguimientoPedidosActivity`.
 *
 * Integra:
 * - Deep link `pizzeria://pedido/{codigo}` resaltado automáticamente.
 * - Monitor en vivo de `BroadcastReceiver` + `PedidoNotificacionService`.
 * - Consulta en tiempo real y exportación sobre `PedidosContentProvider` (SQLite + `ContentResolver`).
 * - Listado reactivo con `LazyColumn(key = { it.id })` y tarjetas expandibles `PedidoExpandibleCard`.
 */
@Composable
fun SeguimientoPedidosScreen(
    viewModel: PedidosViewModel,
    estadoSistema: EstadoSistemaUi,
    modoPersonal: Boolean,
    origenEnlace: String?,
    onVolver: () -> Unit,
    onSincronizarSistema: () -> Unit,
    onPedidoActualizado: (Pedido) -> Unit,
    onCompartirTexto: (asunto: String, contenido: String) -> Unit,
    onLlamarTelefono: (String) -> Unit
) {
    val context = LocalContext.current
    val estado by viewModel.uiState.collectAsState()
    val pedidos by viewModel.pedidosFiltrados.collectAsState()

    var cantidadProvider by remember { mutableStateOf<Int?>(null) }
    var reporteProvider by remember { mutableStateOf("") }

    SeguimientoPedidosContent(
        estado = estado,
        pedidos = pedidos,
        estadoSistema = estadoSistema,
        modoPersonal = modoPersonal,
        origenEnlace = origenEnlace,
        cantidadProvider = cantidadProvider,
        reporteProvider = reporteProvider,
        onVolver = onVolver,
        onSincronizarSistema = onSincronizarSistema,
        onConsultarProvider = {
            val (conteo, reporte) = PedidosDatabaseHelper.exportarDesdeContentProvider(context)
            cantidadProvider = conteo
            reporteProvider = reporte
        },
        onCompartirReporteProvider = {
            val (_, reporte) = if (reporteProvider.isNotBlank()) {
                Pair(cantidadProvider ?: 0, reporteProvider)
            } else {
                PedidosDatabaseHelper.exportarDesdeContentProvider(context)
            }
            onCompartirTexto("Exportación SQLite Pedidos · PizzeriaApp", reporte)
        },
        onConsultaChange = viewModel::onConsultaChange,
        onEstadoFiltroChange = viewModel::onEstadoFiltroChange,
        onLimpiarFiltros = viewModel::limpiarFiltros,
        onAvanzarEstado = { ped -> viewModel.avanzarEstado(ped.id, onActualizado = onPedidoActualizado) },
        onAsignarRepartidor = { ped -> viewModel.asignarRepartidor(ped.id, null, onPedidoActualizado) },
        onCompartirPedido = { ped ->
            onCompartirTexto("Comprobante Pedido #${ped.codigoCorto}", ped.resumenParaCompartir())
        },
        onLlamarPedido = { ped ->
            val fono = ped.repartidor?.telefono ?: ped.cliente.telefono
            onLlamarTelefono(fono)
        },
        onLimpiarMensaje = viewModel::limpiarMensaje
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeguimientoPedidosContent(
    estado: PedidosUiState,
    pedidos: List<Pedido>,
    estadoSistema: EstadoSistemaUi,
    modoPersonal: Boolean,
    origenEnlace: String?,
    cantidadProvider: Int?,
    reporteProvider: String,
    onVolver: () -> Unit,
    onSincronizarSistema: () -> Unit,
    onConsultarProvider: () -> Unit,
    onCompartirReporteProvider: () -> Unit,
    onConsultaChange: (String) -> Unit,
    onEstadoFiltroChange: (EstadoPedido?) -> Unit,
    onLimpiarFiltros: () -> Unit,
    onAvanzarEstado: (Pedido) -> Unit,
    onAsignarRepartidor: (Pedido) -> Unit,
    onCompartirPedido: (Pedido) -> Unit,
    onLlamarPedido: (Pedido) -> Unit,
    onLimpiarMensaje: () -> Unit
) {
    Scaffold(
        containerColor = ObsidianCanvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceLow,
                    titleContentColor = WarmFlour
                ),
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = WarmFlour
                        )
                    }
                },
                title = {
                    Column {
                        Text("Seguimiento en Vivo & SQLite", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = estado.codigoDestacado?.let { "Enlace directo: #$it" }
                                ?: "Pedidos en tiempo real, Service y ContentProvider",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSincronizarSistema) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sincronizar pedidos",
                            tint = EmberPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!origenEnlace.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EmberPrimary.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceHigh)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            StitchPillBadge(texto = "DEEP LINK ACTION_VIEW RESUELTO")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "URI recibida: $origenEnlace",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmFlour
                            )
                        }
                    }
                }
            }

            item {
                BannerSistemaCard(
                    estado = estadoSistema,
                    onSincronizar = onSincronizarSistema
                )
            }

            // Tarjeta de integración nativa ContentProvider + SQLite
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineGlass, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PedidosContentProvider (SQLite)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmFlour
                                )
                                Text(
                                    text = PedidosContract.CONTENT_URI.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldenAmber
                                )
                            }
                            cantidadProvider?.let { total ->
                                StitchPillBadge(
                                    texto = "$total filas",
                                    colorTexto = WildBasilLight
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onConsultarProvider,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                            ) {
                                Text("Consultar SQLite", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onCompartirReporteProvider,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Exportar", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        AnimatedVisibility(
                            visible = reporteProvider.isNotBlank(),
                            enter = fadeIn(tween(240)) + expandVertically(),
                            exit = fadeOut(tween(200)) + shrinkVertically()
                        ) {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = SurfaceHigh)
                            ) {
                                Text(
                                    text = reporteProvider.trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmFlour,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                IndicadorProgresoCard(visible = estado.cargando, mensaje = estado.mensajeCarga)
                AvisoEstadoAnimado(
                    mensaje = estado.mensajeEstado,
                    esError = estado.esError,
                    onCerrar = onLimpiarMensaje
                )
            }

            // Buscador y chips de estado
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estado.consulta,
                        onValueChange = onConsultaChange,
                        label = { Text("Buscar por código, cliente o pizza") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = estado.estadoFiltro == null,
                            onClick = { onEstadoFiltroChange(null) },
                            label = { Text("Todos") }
                        )
                        EstadoPedido.entries.forEach { est ->
                            FilterChip(
                                selected = estado.estadoFiltro == est,
                                onClick = {
                                    onEstadoFiltroChange(if (estado.estadoFiltro == est) null else est)
                                },
                                label = { Text(est.etiqueta) }
                            )
                        }
                    }
                }
            }

            if (pedidos.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No se encontraron pedidos con el filtro actual.", style = MaterialTheme.typography.titleSmall, color = WarmFlour)
                            OutlinedButton(onClick = onLimpiarFiltros) {
                                Text("Ver todos los pedidos")
                            }
                        }
                    }
                }
            } else {
                items(pedidos, key = { it.id }) { pedido ->
                    val esDestacado = estado.codigoDestacado != null &&
                        pedido.codigoCorto.equals(estado.codigoDestacado, ignoreCase = true)
                    PedidoExpandibleCard(
                        pedido = pedido,
                        modoPersonal = modoPersonal,
                        destacado = esDestacado,
                        onAvanzarEstado = if (modoPersonal) ({ onAvanzarEstado(pedido) }) else null,
                        onAsignarRepartidor = if (modoPersonal) ({ onAsignarRepartidor(pedido) }) else null,
                        onCompartir = { onCompartirPedido(pedido) },
                        onLlamar = { onLlamarPedido(pedido) }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SeguimientoPedidosPreview() {
    PizzeriaEftTheme {
        SeguimientoPedidosContent(
            estado = PedidosUiState(codigoDestacado = "PIZ101"),
            pedidos = emptyList(),
            estadoSistema = EstadoSistemaUi(),
            modoPersonal = true,
            origenEnlace = "pizzeria://pedido/PIZ101",
            cantidadProvider = 4,
            reporteProvider = "#PIZ101 | Carolina Delgado | Express 25 min | En camino",
            onVolver = {},
            onSincronizarSistema = {},
            onConsultarProvider = {},
            onCompartirReporteProvider = {},
            onConsultaChange = {},
            onEstadoFiltroChange = {},
            onLimpiarFiltros = {},
            onAvanzarEstado = {},
            onAsignarRepartidor = {},
            onCompartirPedido = {},
            onLlamarPedido = {},
            onLimpiarMensaje = {}
        )
    }
}
