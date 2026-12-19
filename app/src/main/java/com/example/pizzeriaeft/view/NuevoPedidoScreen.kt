package com.example.pizzeriaeft.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.ItemPedido
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.TamanoPizza
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.util.clp
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.StitchPillBadge
import com.example.pizzeriaeft.view.components.aDrawableRes
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.ObsidianCanvas
import com.example.pizzeriaeft.view.theme.OutlineSubtle
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceHighest
import com.example.pizzeriaeft.view.theme.SurfaceLow
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilBg
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.PedidosUiState
import com.example.pizzeriaeft.viewmodel.PedidosViewModel

/**
 * Pantalla completa de personalización y creación de pedidos alojada por `NuevoPedidoActivity`.
 *
 * Permite elegir cliente, variedad artesanal (con fotografía `.webp`), tamaño, tipo de masa,
 * ingredientes extra (`+$ 990` c/u), cantidad validada en tiempo real (`1..100`), modalidad
 * de entrega (`Express 25 min` / `Retiro en Horno`), dirección y preferencias (incluyendo texto
 * precargado mediante Intent implícito `ACTION_SEND`).
 */
@Composable
fun NuevoPedidoScreen(
    viewModel: PedidosViewModel,
    actorActual: String,
    textoExternoRecibido: String?,
    onVolver: () -> Unit,
    onPedidoCreado: (Pedido) -> Unit,
    onCompartirPedido: (Pedido) -> Unit,
    onAbrirSeguimientoPedido: (String) -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val clientes by viewModel.clientes.collectAsState()
    val pizzas by viewModel.pizzas.collectAsState()

    NuevoPedidoContent(
        estado = estado,
        clientes = clientes,
        pizzas = pizzas,
        textoExternoRecibido = textoExternoRecibido,
        onVolver = onVolver,
        onSeleccionarCliente = viewModel::seleccionarCliente,
        onSeleccionarPizza = viewModel::seleccionarPizza,
        onSeleccionarTamano = viewModel::seleccionarTamano,
        onSeleccionarMasa = viewModel::seleccionarMasa,
        onAlternarExtra = viewModel::alternarExtra,
        onCantidadChange = viewModel::onCantidadChange,
        onAgregarAlCarrito = viewModel::agregarPersonalizadaAlCarrito,
        onEliminarItemCarrito = viewModel::eliminarItemCarrito,
        onModalidadChange = viewModel::onModalidadEntregaChange,
        onDireccionChange = viewModel::onDireccionEntregaChange,
        onPreferenciasChange = viewModel::onPreferenciasEntregaChange,
        onConfirmarPedido = {
            viewModel.confirmarPedidoDesdeCarrito(
                actor = actorActual,
                onCreado = onPedidoCreado
            )
        },
        onLimpiarMensaje = viewModel::limpiarMensaje,
        onCompartirPedido = onCompartirPedido,
        onAbrirSeguimientoPedido = onAbrirSeguimientoPedido
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun NuevoPedidoContent(
    estado: PedidosUiState,
    clientes: List<Cliente>,
    pizzas: List<PizzaProducto>,
    textoExternoRecibido: String?,
    onVolver: () -> Unit,
    onSeleccionarCliente: (String) -> Unit,
    onSeleccionarPizza: (Int) -> Unit,
    onSeleccionarTamano: (TamanoPizza) -> Unit,
    onSeleccionarMasa: (TipoMasaFavorita) -> Unit,
    onAlternarExtra: (String) -> Unit,
    onCantidadChange: (String) -> Unit,
    onAgregarAlCarrito: () -> Unit,
    onEliminarItemCarrito: (Int) -> Unit,
    onModalidadChange: (ModalidadEntrega) -> Unit,
    onDireccionChange: (String) -> Unit,
    onPreferenciasChange: (String) -> Unit,
    onConfirmarPedido: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    onCompartirPedido: (Pedido) -> Unit,
    onAbrirSeguimientoPedido: (String) -> Unit
) {
    val pizzaActiva = pizzas.find { it.id == estado.pizzaSeleccionadaId } ?: pizzas.firstOrNull()
    val precioEstimadoPersonalizada = pizzaActiva?.let { p ->
        val extrasClp = estado.extrasSeleccionados.size * ItemPedido.PRECIO_EXTRA_CLP
        val cant = estado.cantidadTexto.toIntOrNull()?.coerceIn(1, 100) ?: 1
        (p.precioPorTamano(estado.tamanoSeleccionado) + extrasClp) * cant
    } ?: 0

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
                        Text("Personalizar Nuevo Pedido", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Horno a leña 480° · Arma tu orden paso a paso",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!textoExternoRecibido.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GoldenAmber.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceHigh)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            StitchPillBadge(texto = "INTENT IMPLÍCITO ACTION_SEND RECIBIDO")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Nota precargada desde otra app: \"$textoExternoRecibido\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmFlour
                            )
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

            // Tarjeta de confirmación inmediata si acaba de registrar un pedido
            estado.ultimoPedidoConfirmado?.let { confirmado ->
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, WildBasilLight, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = WildBasilBg)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "¡Pedido #${confirmado.codigoCorto} Confirmado!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WildBasilLight
                                )
                                Text(
                                    text = confirmado.total.clp(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmFlour
                                )
                            }
                            Text(
                                text = "${confirmado.cliente.nombre} · ${confirmado.cantidadTotalPizzas} u. · ${confirmado.modalidadEntrega.etiqueta}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmFlour
                            )
                            Text(
                                text = "Enlace directo: pizzeria://pedido/${confirmado.codigoCorto}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldenAmber
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onAbrirSeguimientoPedido(confirmado.codigoCorto) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                                ) {
                                    Text("Seguir (Deep Link)", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onCompartirPedido(confirmado) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Compartir", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // 1. Selección de Cliente
            item {
                SeccionCard(titulo = "1. Cliente solicitante") {
                    if (clientes.isEmpty()) {
                        Text(
                            text = "No hay clientes registrados todavía.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorLight
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            clientes.forEach { cli ->
                                val seleccionado = cli.id == estado.clienteSeleccionadoId
                                FilterChip(
                                    selected = seleccionado,
                                    onClick = { onSeleccionarCliente(cli.id) },
                                    label = { Text("${cli.nombre} (${cli.categoria.etiqueta})") },
                                    leadingIcon = if (seleccionado) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmberPrimary.copy(alpha = 0.25f),
                                        selectedLabelColor = WarmFlour
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Selección de Pizza Artesanal
            item {
                SeccionCard(titulo = "2. Elige tu pizza artesanal") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(pizzas, key = { it.id }) { pizza ->
                            val seleccionada = pizza.id == pizzaActiva?.id
                            Card(
                                modifier = Modifier
                                    .width(172.dp)
                                    .border(
                                        width = if (seleccionada) 2.dp else 1.dp,
                                        color = if (seleccionada) EmberPrimary else HairlineGlass,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSeleccionarPizza(pizza.id) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (seleccionada) SurfaceHighest else SurfaceHigh
                                )
                            ) {
                                Column {
                                    Image(
                                        painter = painterResource(id = pizza.imagenKey.aDrawableRes()),
                                        contentDescription = pizza.nombre,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                    )
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = pizza.nombre,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = WarmFlour,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = pizza.categoria.etiqueta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldenAmber
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Desde ${pizza.precioBase.clp()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EmberPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Personalización: Tamaño, Masa, Extras y Cantidad
            item {
                SeccionCard(titulo = "3. Personaliza tamaño, masa e ingredientes extra") {
                    Text("Tamaño", style = MaterialTheme.typography.labelMedium, color = GoldenAmber)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TamanoPizza.entries.forEach { tam ->
                            val activo = estado.tamanoSeleccionado == tam
                            FilterChip(
                                selected = activo,
                                onClick = { onSeleccionarTamano(tam) },
                                label = {
                                    Text(
                                        text = "${tam.etiqueta} (${tam.porciones}p)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Masa artesanal", style = MaterialTheme.typography.labelMedium, color = GoldenAmber)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TipoMasaFavorita.entries.forEach { masa ->
                            FilterChip(
                                selected = estado.masaSeleccionada == masa,
                                onClick = { onSeleccionarMasa(masa) },
                                label = { Text(masa.etiqueta) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Ingredientes extra (+${ItemPedido.PRECIO_EXTRA_CLP.clp()} c/u)",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldenAmber
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ItemPedido.EXTRAS_DISPONIBLES.forEach { extra ->
                            val marcado = extra in estado.extrasSeleccionados
                            FilterChip(
                                selected = marcado,
                                onClick = { onAlternarExtra(extra) },
                                label = { Text(extra, style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = if (marcado) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = estado.cantidadTexto,
                            onValueChange = onCantidadChange,
                            label = { Text("Cantidad (1..100)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = estado.errorCantidad != null,
                            supportingText = {
                                estado.errorCantidad?.let { Text(it, color = ErrorLight) }
                            },
                            modifier = Modifier.weight(0.45f)
                        )
                        Button(
                            onClick = onAgregarAlCarrito,
                            enabled = estado.errorCantidad == null && estado.cantidadTexto.isNotBlank(),
                            modifier = Modifier
                                .weight(0.55f)
                                .padding(top = 6.dp)
                                .height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Agregar (${precioEstimadoPersonalizada.clp()})", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 4. Carrito de la orden actual
            item {
                AnimatedVisibility(
                    visible = estado.itemsCarrito.isNotEmpty(),
                    enter = fadeIn(tween(240)) + expandVertically(),
                    exit = fadeOut(tween(200)) + shrinkVertically()
                ) {
                    SeccionCard(titulo = "4. Tu carrito (${estado.cantidadTotalCarrito} unidades)") {
                        estado.itemsCarrito.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.resumenLinea(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmFlour
                                    )
                                    Text(
                                        text = item.subtotalItem.clp(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmberPrimary
                                    )
                                }
                                IconButton(onClick = { onEliminarItemCarrito(idx) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Quitar pizza",
                                        tint = ErrorLight
                                    )
                                }
                            }
                            if (idx < estado.itemsCarrito.lastIndex) {
                                HorizontalDivider(color = OutlineSubtle)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal estimado (antes de descuentos e IVA)", style = MaterialTheme.typography.bodySmall, color = GoldenAmber)
                            Text(
                                text = estado.subtotalCarritoEstimado.clp(),
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmFlour
                            )
                        }
                    }
                }
            }

            // 5. Modalidad, Dirección y Preferencias de Entrega
            item {
                SeccionCard(titulo = "5. Entrega y preferencias") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModalidadEntrega.entries.forEach { mod ->
                            FilterChip(
                                selected = estado.modalidadEntrega == mod,
                                onClick = { onModalidadChange(mod) },
                                label = {
                                    Text(
                                        text = "${mod.etiqueta} (${if (mod.recargoEnvio == 0) "Gratis" else mod.recargoEnvio.clp()})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (estado.modalidadEntrega == ModalidadEntrega.EXPRESS) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = estado.direccionEntrega,
                            onValueChange = onDireccionChange,
                            label = { Text("Dirección de entrega") },
                            placeholder = { Text("Ej: Av. Providencia 1240, Depto 402") },
                            singleLine = true,
                            isError = estado.errorDireccion != null,
                            supportingText = {
                                estado.errorDireccion?.let { Text(it, color = ErrorLight) }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = estado.preferenciasEntrega,
                        onValueChange = onPreferenciasChange,
                        label = { Text("Preferencias / instrucciones de entrega (opcional)") },
                        placeholder = { Text("Ej: Sin orégano, tocar timbre 2 veces, salsa aparte") },
                        minLines = 2,
                        maxLines = 3,
                        isError = estado.errorPreferencias != null,
                        supportingText = {
                            estado.errorPreferencias?.let { Text(it, color = ErrorLight) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Botón Confirmar Pedido
            item {
                Button(
                    onClick = onConfirmarPedido,
                    enabled = !estado.cargando &&
                        estado.errorCantidad == null &&
                        estado.errorDireccion == null &&
                        estado.errorPreferencias == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    val etiquetaBoton = if (estado.itemsCarrito.isEmpty()) {
                        "Confirmar Pedido Directo (${precioEstimadoPersonalizada.clp()})"
                    } else {
                        "Confirmar Pedido (${estado.cantidadTotalCarrito} u. · ${estado.subtotalCarritoEstimado.clp()}+)"
                    }
                    Text(
                        text = etiquetaBoton,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SeccionCard(
    titulo: String,
    contenido: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, HairlineGlass, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                color = WarmFlour
            )
            Spacer(modifier = Modifier.height(10.dp))
            contenido()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NuevoPedidoPreview() {
    PizzeriaEftTheme {
        NuevoPedidoContent(
            estado = PedidosUiState(
                direccionEntrega = "Av. Providencia 1240, Depto 402",
                extrasSeleccionados = setOf("Extra Mozzarella", "Albahaca Fresca")
            ),
            clientes = emptyList(),
            pizzas = emptyList(),
            textoExternoRecibido = "Sin cebolla, entregar en conserjería",
            onVolver = {},
            onSeleccionarCliente = {},
            onSeleccionarPizza = {},
            onSeleccionarTamano = {},
            onSeleccionarMasa = {},
            onAlternarExtra = {},
            onCantidadChange = {},
            onAgregarAlCarrito = {},
            onEliminarItemCarrito = {},
            onModalidadChange = {},
            onDireccionChange = {},
            onPreferenciasChange = {},
            onConfirmarPedido = {},
            onLimpiarMensaje = {},
            onCompartirPedido = {},
            onAbrirSeguimientoPedido = {}
        )
    }
}
