package com.example.pizzeriaeft.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.EstadoRepartidor
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.Repartidor
import com.example.pizzeriaeft.repository.OrdenCatalogo
import com.example.pizzeriaeft.util.clp
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.DialogoConfirmacionEliminar
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.NapoliPillBadge
import com.example.pizzeriaeft.view.components.aDrawableRes
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceHighest
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.CatalogoLogisticaViewModel
import com.example.pizzeriaeft.viewmodel.SubseccionCatalogo

/**
 * Pantalla unificada de **Menú & Logística** con `Crossfade` entre 3 subsecciones:
 * 1. **Catálogo de Pizzas (CRUD + categorías + promos + ordenamiento)**
 * 2. **Repartidores (CRUD + estado en vivo Disponible/En ruta/Descanso)**
 * 3. **Inventario de Ingredientes (alertas de stock + reposición rápida)**
 */
@Composable
fun CatalogoLogisticaScreen(
    viewModel: CatalogoLogisticaViewModel,
    onLlamarRepartidor: (String) -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val pizzas by viewModel.pizzasFiltradas.collectAsState()
    val repartidores by viewModel.repartidores.collectAsState()
    val inventario by viewModel.inventario.collectAsState()

    var pizzaAEliminar by remember { mutableStateOf<PizzaProducto?>(null) }
    var repAEliminar by remember { mutableStateOf<Repartidor?>(null) }

    pizzaAEliminar?.let { p ->
        DialogoConfirmacionEliminar(
            titulo = "Eliminar del catálogo",
            mensaje = "¿Deseas eliminar '${p.nombre}' del menú?",
            onConfirmar = {
                viewModel.eliminarPizza(p.id)
                pizzaAEliminar = null
            },
            onCancelar = { pizzaAEliminar = null }
        )
    }

    repAEliminar?.let { r ->
        DialogoConfirmacionEliminar(
            titulo = "Eliminar repartidor",
            mensaje = "¿Deseas retirar a ${r.nombre} de la flota?",
            onConfirmar = {
                viewModel.eliminarRepartidor(r.id)
                repAEliminar = null
            },
            onCancelar = { repAEliminar = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Selector de subsecciones
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .background(SurfaceContainer, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SubseccionCatalogo.entries.forEach { sub ->
                val activa = estado.subseccion == sub
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (activa) EmberPrimary else Color.Transparent, RoundedCornerShape(50))
                        .clickable { viewModel.cambiarSubseccion(sub) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sub.etiqueta,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activa) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IndicadorProgresoCard(visible = estado.cargando, mensaje = estado.mensajeCarga)
            AvisoEstadoAnimado(mensaje = estado.mensajeEstado, esError = estado.esError, onCerrar = viewModel::limpiarMensaje)
        }

        Crossfade(
            targetState = estado.subseccion,
            animationSpec = tween(240),
            label = "subseccion_catalogo_crossfade"
        ) { sub ->
            when (sub) {
                SubseccionCatalogo.PIZZAS -> VistaCatalogoPizzas(
                    viewModel = viewModel,
                    pizzas = pizzas,
                    onEliminarSolicitado = { pizzaAEliminar = it }
                )

                SubseccionCatalogo.REPARTIDORES -> VistaRepartidores(
                    viewModel = viewModel,
                    repartidores = repartidores,
                    onLlamar = onLlamarRepartidor,
                    onEliminarSolicitado = { repAEliminar = it }
                )

                SubseccionCatalogo.INVENTARIO -> VistaInventario(
                    inventario = inventario,
                    onReponer = { nombre -> viewModel.reponerInsumo(nombre, 10) }
                )
            }
        }
    }
}

@Composable
private fun VistaCatalogoPizzas(
    viewModel: CatalogoLogisticaViewModel,
    pizzas: List<PizzaProducto>,
    onEliminarSolicitado: (PizzaProducto) -> Unit
) {
    val estado by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "acciones_pizzas") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Catálogo (${pizzas.size})", style = MaterialTheme.typography.titleLarge, color = WarmFlour)
                Button(
                    onClick = {
                        if (estado.formularioPizzaAbierto) viewModel.cerrarFormularioPizza() else viewModel.abrirFormularioNuevaPizza()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (estado.formularioPizzaAbierto) "Cerrar" else "Nueva Pizza")
                }
            }
        }

        item(key = "form_pizza") {
            AnimatedVisibility(
                visible = estado.formularioPizzaAbierto,
                enter = fadeIn(tween(240)) + expandVertically(),
                exit = fadeOut(tween(200)) + shrinkVertically()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, EmberPrimary.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceHigh)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (estado.editandoPizzaId != null) "Editar Receta" else "Crear Pizza / Combo",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldenAmber
                        )
                        OutlinedTextField(
                            value = estado.pizzaNombre,
                            onValueChange = viewModel::onPizzaNombreChange,
                            label = { Text("Nombre de la pizza") },
                            isError = estado.errorPizzaNombre != null,
                            supportingText = { estado.errorPizzaNombre?.let { Text(it) } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = estado.pizzaSubtitulo,
                            onValueChange = viewModel::onPizzaSubtituloChange,
                            label = { Text("Subtítulo artesanal") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = estado.pizzaPrecioTexto,
                                onValueChange = viewModel::onPizzaPrecioChange,
                                label = { Text("Precio CLP") },
                                isError = estado.errorPizzaPrecio != null,
                                supportingText = { estado.errorPizzaPrecio?.let { Text(it) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = estado.pizzaDescuentoTexto,
                                onValueChange = viewModel::onPizzaDescuentoChange,
                                label = { Text("% Promo") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(100.dp)
                            )
                        }
                        OutlinedTextField(
                            value = estado.pizzaIngredientesTexto,
                            onValueChange = viewModel::onPizzaIngredientesChange,
                            label = { Text("Ingredientes (separados por coma)") },
                            isError = estado.errorPizzaIngredientes != null,
                            supportingText = { estado.errorPizzaIngredientes?.let { Text(it) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CategoriaPizza.entries.forEach { cat ->
                                FilterChip(
                                    selected = estado.pizzaCategoria == cat,
                                    onClick = { viewModel.onPizzaCategoriaChange(cat) },
                                    label = { Text(cat.etiqueta) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = viewModel::guardarPizza,
                                enabled = !estado.cargando && estado.formularioPizzaValido,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (estado.editandoPizzaId != null) "Guardar cambios" else "Agregar al menú")
                            }
                            OutlinedButton(onClick = viewModel::cerrarFormularioPizza, shape = RoundedCornerShape(12.dp)) {
                                Text("Cancelar")
                            }
                        }
                    }
                }
            }
        }

        item(key = "filtros_pizzas") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = estado.consultaPizza,
                    onValueChange = viewModel::onConsultaPizzaChange,
                    placeholder = { Text("Buscar pizza o ingrediente...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = estado.categoriaFiltro == null, onClick = { viewModel.onCategoriaFiltroChange(null) }, label = { Text("Todas") })
                    FilterChip(selected = estado.soloPromos, onClick = { viewModel.onSoloPromosChange(!estado.soloPromos) }, label = { Text("Promos") })
                    CategoriaPizza.entries.forEach { cat ->
                        FilterChip(selected = estado.categoriaFiltro == cat, onClick = { viewModel.onCategoriaFiltroChange(cat) }, label = { Text(cat.etiqueta) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Orden:", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                    OrdenCatalogo.entries.forEach { ord ->
                        val activo = estado.ordenCatalogo == ord
                        Box(
                            modifier = Modifier
                                .background(if (activo) EmberPrimary else SurfaceHighest, RoundedCornerShape(50))
                                .clickable { viewModel.onOrdenCatalogoChange(ord) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(ord.etiqueta, style = MaterialTheme.typography.labelSmall, color = if (activo) Color.White else WarmFlour)
                        }
                    }
                }
            }
        }

        items(pizzas, key = { it.id }) { pizza ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, HairlineGlass, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = pizza.imagenKey.aDrawableRes()),
                        contentDescription = pizza.nombre,
                        modifier = Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(pizza.nombre, style = MaterialTheme.typography.titleMedium, color = WarmFlour)
                        Text("${pizza.categoria.etiqueta} · ${pizza.precioBase.clp()}", style = MaterialTheme.typography.labelMedium, color = EmberPrimary)
                        pizza.etiquetaPromocionEfectiva()?.let {
                            NapoliPillBadge(texto = it, colorTexto = GoldenAmber)
                        }
                        Text(
                            text = pizza.ingredientes.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Column {
                        IconButton(onClick = { viewModel.cargarPizzaParaEdicion(pizza) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar pizza", tint = GoldenAmber)
                        }
                        IconButton(onClick = { onEliminarSolicitado(pizza) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar pizza", tint = ErrorLight)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VistaRepartidores(
    viewModel: CatalogoLogisticaViewModel,
    repartidores: List<Repartidor>,
    onLlamar: (String) -> Unit,
    onEliminarSolicitado: (Repartidor) -> Unit
) {
    val estado by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_rep") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Flota de Repartidores (${repartidores.size})", style = MaterialTheme.typography.titleLarge, color = WarmFlour)
                Button(
                    onClick = { viewModel.toggleFormularioRepartidor(!estado.formularioRepartidorAbierto) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (estado.formularioRepartidorAbierto) "Cerrar" else "Nuevo")
                }
            }
        }

        item(key = "form_rep") {
            AnimatedVisibility(visible = estado.formularioRepartidorAbierto) {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, EmberPrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = SurfaceHigh)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = estado.repNombre, onValueChange = viewModel::onRepNombreChange, label = { Text("Nombre repartidor") }, isError = estado.errorRepNombre != null, supportingText = { estado.errorRepNombre?.let { Text(it) } }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = estado.repTelefono, onValueChange = viewModel::onRepTelefonoChange, label = { Text("Teléfono") }, isError = estado.errorRepTelefono != null, supportingText = { estado.errorRepTelefono?.let { Text(it) } }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = estado.repZona, onValueChange = viewModel::onRepZonaChange, label = { Text("Zona cobertura") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = estado.repDistanciaTexto, onValueChange = viewModel::onRepDistanciaChange, label = { Text("Km") }, isError = estado.errorRepDistancia != null, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.width(90.dp))
                        }
                        OutlinedTextField(value = estado.repVehiculo, onValueChange = viewModel::onRepVehiculoChange, label = { Text("Vehículo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = viewModel::crearRepartidor,
                            enabled = !estado.cargando && estado.formularioRepValido,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Agregar Repartidor")
                        }
                    }
                }
            }
        }

        items(repartidores, key = { it.id }) { rep ->
            val colorEstado = when (rep.estado) {
                EstadoRepartidor.DISPONIBLE -> WildBasilLight
                EstadoRepartidor.EN_RUTA -> EmberPrimary
                EstadoRepartidor.DESCANSO -> GoldenAmber
            }
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, HairlineGlass, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(rep.nombre, style = MaterialTheme.typography.titleMedium, color = WarmFlour)
                                NapoliPillBadge(texto = rep.estado.etiqueta, colorTexto = colorEstado)
                            }
                            Text("${rep.vehiculo} · ${rep.zona} (${rep.distanciaKm} km)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Entregas completadas: ${rep.entregasCompletadas}", style = MaterialTheme.typography.labelSmall, color = WildBasilLight)
                        }
                        Row {
                            IconButton(onClick = { onLlamar(rep.telefono) }) {
                                Icon(Icons.Default.Call, contentDescription = "Llamar repartidor", tint = GoldenAmber)
                            }
                            IconButton(onClick = { onEliminarSolicitado(rep) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar repartidor", tint = ErrorLight)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EstadoRepartidor.entries.forEach { est ->
                            FilterChip(
                                selected = rep.estado == est,
                                onClick = { viewModel.cambiarEstadoRepartidor(rep.id, est) },
                                label = { Text(est.etiqueta, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VistaInventario(
    inventario: List<com.example.pizzeriaeft.model.InsumoInventario>,
    onReponer: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(inventario, key = { it.nombre }) { insumo ->
            val color = when {
                insumo.cantidad <= 0 -> ErrorLight
                insumo.requiereReposicion -> GoldenAmber
                else -> WildBasilLight
            }
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(insumo.nombre, style = MaterialTheme.typography.titleSmall, color = WarmFlour)
                        Text("${insumo.cantidad} unidades · ${insumo.estadoStock}", style = MaterialTheme.typography.bodySmall, color = color)
                    }
                    OutlinedButton(onClick = { onReponer(insumo.nombre) }, shape = RoundedCornerShape(10.dp)) {
                        Text("+10 Reponer", style = MaterialTheme.typography.labelSmall, color = EmberPrimary)
                    }
                }
            }
        }
    }
}
