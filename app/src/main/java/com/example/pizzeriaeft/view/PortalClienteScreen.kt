package com.example.pizzeriaeft.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.R
import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.CuentaUsuario
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.util.FormatoFecha
import com.example.pizzeriaeft.util.clp
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.PedidoExpandibleCard
import com.example.pizzeriaeft.view.components.StitchPillBadge
import com.example.pizzeriaeft.view.components.aDrawableRes
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceLow
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.CatalogoLogisticaViewModel
import com.example.pizzeriaeft.viewmodel.ClientesViewModel
import com.example.pizzeriaeft.viewmodel.DashboardViewModel
import com.example.pizzeriaeft.viewmodel.PedidosViewModel

/**
 * Menú Artesanal estilo Stitch para el **Portal Cliente**:
 * - Selector Express 25 min / Retiro en Horno.
 * - Hero editorial Margherita di Bufala + cápsulas *Secretos del Horno* (`.webp`).
 * - Filtros por categoría, agregado rápido, personalizador y barra flotante *"Al Horno →"*.
 */
@Composable
fun ClienteMenuScreen(
    cuenta: CuentaUsuario,
    catalogoViewModel: CatalogoLogisticaViewModel,
    pedidosViewModel: PedidosViewModel,
    onPersonalizarPizza: (clienteId: String?, pizzaId: Int) -> Unit,
    onPedidoConfirmado: (Pedido) -> Unit
) {
    val catEstado by catalogoViewModel.uiState.collectAsState()
    val pizzas by catalogoViewModel.pizzasFiltradas.collectAsState()
    val pedEstado by pedidosViewModel.uiState.collectAsState()

    LaunchedEffect(cuenta.clienteId) {
        cuenta.clienteId?.let { pedidosViewModel.seleccionarCliente(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "toggle_entrega_cliente") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceLow, RoundedCornerShape(50))
                        .padding(4.dp)
                ) {
                    ModalidadEntrega.entries.forEach { mod ->
                        val activa = pedEstado.modalidadEntrega == mod
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (activa) EmberPrimary else Color.Transparent, RoundedCornerShape(50))
                                .clickable { pedidosViewModel.onModalidadEntregaChange(mod) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mod.etiqueta,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (activa) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "feedback_menu_cliente") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndicadorProgresoCard(visible = pedEstado.cargando, mensaje = pedEstado.mensajeCarga)
                    AvisoEstadoAnimado(
                        mensaje = pedEstado.mensajeEstado,
                        esError = pedEstado.esError,
                        onCerrar = pedidosViewModel::limpiarMensaje
                    )
                }
            }

            // Hero Editorial Selección Maestro (Stitch)
            pizzas.firstOrNull()?.let { destacada ->
                item(key = "hero_maestro") {
                    HeroPizzaCard(
                        pizza = destacada,
                        onAgregar = { pedidosViewModel.agregarRapidoAlCarrito(destacada) },
                        onPersonalizar = { onPersonalizarPizza(cuenta.clienteId, destacada.id) }
                    )
                }
            }

            // Cápsulas Secretos del Horno (reutilizando tus 4 imágenes .webp)
            item(key = "secretos_horno") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Secretos del Horno", style = MaterialTheme.typography.titleMedium, color = WarmFlour)
                        Text("Tradición 480°", style = MaterialTheme.typography.labelMedium, color = GoldenAmber)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CapsulaSecretoHorno(R.drawable.secreto_horno, "480° Piedra", "Leña Roble")
                        CapsulaSecretoHorno(R.drawable.secreto_tomate, "D.O.P. Puro", "San Marzano")
                        CapsulaSecretoHorno(R.drawable.secreto_queso, "Fior di Latte", "Frescura 24h")
                        CapsulaSecretoHorno(R.drawable.secreto_vino, "Maridaje", "Vinos & Birra")
                    }
                }
            }

            item(key = "categorias_menu_cliente") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = catEstado.categoriaFiltro == null, onClick = { catalogoViewModel.onCategoriaFiltroChange(null) }, label = { Text("Todas") })
                    CategoriaPizza.entries.forEach { cat ->
                        FilterChip(
                            selected = catEstado.categoriaFiltro == cat,
                            onClick = { catalogoViewModel.onCategoriaFiltroChange(cat) },
                            label = { Text(cat.etiqueta) }
                        )
                    }
                }
            }

            items(pizzas, key = { it.id }) { pizza ->
                PizzaEditorialCard(
                    pizza = pizza,
                    onAgregarRapido = { pedidosViewModel.agregarRapidoAlCarrito(pizza) },
                    onPersonalizar = { onPersonalizarPizza(cuenta.clienteId, pizza.id) }
                )
            }
        }

        // Barra flotante de carrito activo ("Tu Orden · Al Horno →")
        if (pedEstado.cantidadTotalCarrito > 0) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp)
                    .border(1.dp, EmberPrimary.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceHigh),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TU ORDEN · ${pedEstado.cantidadTotalCarrito} pizza(s)", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                        Text(pedEstado.subtotalCarritoEstimado.clp(), style = MaterialTheme.typography.titleLarge, color = WarmFlour)
                    }
                    Button(
                        onClick = {
                            pedidosViewModel.confirmarPedidoDesdeCarrito(
                                actor = "Portal Cliente (${cuenta.nombre})",
                                onCreado = onPedidoConfirmado
                            )
                        },
                        enabled = !pedEstado.cargando,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                    ) {
                        Text("Al Horno →", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPizzaCard(
    pizza: PizzaProducto,
    onAgregar: () -> Unit,
    onPersonalizar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, HairlineGlass, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                Image(
                    painter = painterResource(id = pizza.imagenKey.aDrawableRes()),
                    contentDescription = pizza.nombre,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent, Color(0xCC211F1E)))
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StitchPillBadge(texto = pizza.insignia, fondo = Color(0xCC211F1E), colorTexto = GoldenAmber)
                    StitchPillBadge(texto = "★ ${pizza.calificacion}", fondo = Color(0xCC211F1E), colorTexto = WildBasilLight)
                }
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pizza.subtitulo.uppercase(), style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                        Text(pizza.nombre, style = MaterialTheme.typography.titleLarge, color = WarmFlour)
                    }
                    Text(pizza.precioBase.clp(), style = MaterialTheme.typography.titleLarge, color = EmberPrimary)
                }
                Text(pizza.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPersonalizar, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Personalizar", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onAgregar,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                    ) {
                        Text("+ Agregar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun CapsulaSecretoHorno(drawableRes: Int, titulo: String, subtitulo: String) {
    Column(
        modifier = Modifier
            .width(98.dp)
            .background(SurfaceContainer, RoundedCornerShape(14.dp))
            .border(1.dp, HairlineGlass, RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = titulo,
            modifier = Modifier.size(48.dp).clip(CircleShape).border(2.dp, EmberPrimary, CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(titulo, style = MaterialTheme.typography.labelSmall, color = WarmFlour)
        Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PizzaEditorialCard(
    pizza: PizzaProducto,
    onAgregarRapido: () -> Unit,
    onPersonalizar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, HairlineGlass, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(125.dp)) {
                Image(
                    painter = painterResource(id = pizza.imagenKey.aDrawableRes()),
                    contentDescription = pizza.nombre,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color(0x44000000), Color(0xCC211F1E)))
                    )
                )
                StitchPillBadge(
                    texto = pizza.etiquetaPromocionEfectiva() ?: pizza.insignia,
                    fondo = Color(0xCC211F1E),
                    colorTexto = GoldenAmber,
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                )
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(pizza.nombre, style = MaterialTheme.typography.titleMedium, color = WarmFlour)
                Text(pizza.subtitulo, style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                Text(pizza.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pizza.precioBase.clp(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = EmberPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPersonalizar, shape = RoundedCornerShape(10.dp)) {
                            Text("Tamaño / Extras", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = onAgregarRapido,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                        ) {
                            Text("+1", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

/** Historial y seguimiento en vivo exclusivo de los pedidos del cliente autenticado. */
@Composable
fun ClienteMisPedidosScreen(
    cuenta: CuentaUsuario,
    pedidosViewModel: PedidosViewModel,
    onCompartirPedido: (Pedido) -> Unit,
    onLlamarRepartidor: (String) -> Unit
) {
    LaunchedEffect(cuenta.correo) {
        pedidosViewModel.fijarFiltroCliente(cuenta.correo)
    }
    val pedidos by pedidosViewModel.pedidosFiltrados.collectAsState()
    val estado by pedidosViewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_mis_pedidos") {
            Column {
                Text("Mis Pedidos e Historial", style = MaterialTheme.typography.headlineSmall, color = WarmFlour)
                Text("Seguimiento en tiempo real de tus órdenes en Artisan Leña (${pedidos.size})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(key = "aviso_mis_pedidos") {
            AvisoEstadoAnimado(mensaje = estado.mensajeEstado, esError = estado.esError, onCerrar = pedidosViewModel::limpiarMensaje)
        }
        if (pedidos.isEmpty()) {
            item(key = "vacio_mis_pedidos") {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SurfaceContainer)) {
                    Text("Aún no registras pedidos. Explora el menú artesanal para hacer tu primera orden.", modifier = Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(pedidos, key = { it.id }) { pedido ->
                PedidoExpandibleCard(
                    pedido = pedido,
                    modoPersonal = false,
                    onCancelarPedido = if (pedido.estado.puedeCancelar) {
                        { pedidosViewModel.cancelarPedido(pedido.id, "Cancelado por el cliente") }
                    } else null,
                    onCompartir = { onCompartirPedido(pedido) },
                    onLlamar = { onLlamarRepartidor(pedido.repartidor?.telefono ?: "+56987654321") }
                )
            }
        }
    }
}

/** Bandeja de notificaciones automáticas de pedidos, recordatorios y promociones del cliente. */
@Composable
fun ClienteAlertasScreen(
    cuenta: CuentaUsuario,
    dashboardViewModel: DashboardViewModel
) {
    val todas by dashboardViewModel.notificaciones.collectAsState()
    val propias = remember(todas, cuenta.correo) {
        todas.filter { it.destinatarioCorreo == null || it.destinatarioCorreo.equals(cuenta.correo, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header_alertas") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notificaciones y Promos", style = MaterialTheme.typography.headlineSmall, color = WarmFlour)
                    Text("${propias.count { !it.leida }} sin leer", style = MaterialTheme.typography.bodySmall, color = GoldenAmber)
                }
                OutlinedButton(onClick = { dashboardViewModel.marcarTodasLeidas(cuenta.correo) }, shape = RoundedCornerShape(10.dp)) {
                    Text("Marcar leídas", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        items(propias, key = { it.id }) { notif ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (notif.leida) HairlineGlass else EmberPrimary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .clickable { dashboardViewModel.marcarNotificacionLeida(notif.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (notif.leida) SurfaceContainer else SurfaceHigh)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StitchPillBadge(texto = notif.tipo.etiqueta, colorTexto = if (notif.leida) WildBasilLight else GoldenAmber)
                        Text(FormatoFecha.hora(notif.timestampEpochMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(notif.titulo, style = MaterialTheme.typography.titleSmall, color = WarmFlour)
                    Text(notif.mensaje, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Perfil del cliente autenticado con edición directa de sus datos y preferencias de compra. */
@Composable
fun ClientePerfilScreen(
    cuenta: CuentaUsuario,
    clientesViewModel: ClientesViewModel,
    onCerrarSesion: () -> Unit
) {
    val todos by clientesViewModel.todosLosClientes.collectAsState()
    val cliente = remember(todos, cuenta) {
        todos.find { it.id == cuenta.clienteId || it.correo.equals(cuenta.correo, ignoreCase = true) }
    }
    val uiState by clientesViewModel.uiState.collectAsState()

    var nombre by remember(cliente?.id) { mutableStateOf(cliente?.nombre ?: cuenta.nombre) }
    var telefono by remember(cliente?.id) { mutableStateOf(cliente?.telefono ?: cuenta.telefono) }
    var direccion by remember(cliente?.id) { mutableStateOf(cliente?.direccion ?: "") }
    var preferencias by remember(cliente?.id) { mutableStateOf(cliente?.preferenciasCompra ?: "") }
    var masa by remember(cliente?.id) { mutableStateOf(cliente?.masaFavorita ?: TipoMasaFavorita.MASA_MADRE) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "perfil_card") {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, HairlineGlass, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StitchPillBadge(texto = "PERFIL CLIENTE · ${cliente?.categoria?.etiqueta ?: "ACTIVO"}", colorTexto = GoldenAmber)
                    Text(cuenta.correo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AvisoEstadoAnimado(mensaje = uiState.mensajeEstado, esError = uiState.esError, onCerrar = clientesViewModel::limpiarMensaje)

                    OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = direccion, onValueChange = { direccion = it }, label = { Text("Dirección habitual") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = preferencias, onValueChange = { preferencias = it }, label = { Text("Preferencias de compra") }, modifier = Modifier.fillMaxWidth())

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TipoMasaFavorita.entries.forEach { m ->
                            FilterChip(selected = masa == m, onClick = { masa = m }, label = { Text(m.etiqueta) })
                        }
                    }

                    cliente?.let { cli ->
                        Button(
                            onClick = {
                                clientesViewModel.cargarParaEdicion(cli)
                                clientesViewModel.onNombreChange(nombre)
                                clientesViewModel.onTelefonoChange(telefono)
                                clientesViewModel.onCorreoChange(cli.correo)
                                clientesViewModel.onDireccionChange(direccion)
                                clientesViewModel.onPreferenciasChange(preferencias)
                                clientesViewModel.onMasaFavoritaChange(masa)
                                clientesViewModel.guardarCliente()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                        ) {
                            Text("Guardar preferencias")
                        }
                    }
                    OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text("Cerrar sesión segura")
                    }
                }
            }
        }
    }
}
