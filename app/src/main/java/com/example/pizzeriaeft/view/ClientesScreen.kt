package com.example.pizzeriaeft.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.OrdenCliente
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.DialogoConfirmacionEliminar
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.NapoliPillBadge
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceHighest
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.ClientesViewModel

/**
 * Pantalla CRUD completa para gestión de Clientes:
 * Crear, Leer, Actualizar, Eliminar (con confirmación), filtrar por categoría (`VIP/Frecuente/Nuevo`),
 * buscar por cualquier campo y ordenar dinámicamente.
 */
@Composable
fun ClientesScreen(
    viewModel: ClientesViewModel,
    onLlamarCliente: (String) -> Unit,
    onCrearPedidoParaCliente: (String) -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val clientes by viewModel.clientesFiltrados.collectAsState()
    var clienteAEliminar by remember { mutableStateOf<Cliente?>(null) }

    clienteAEliminar?.let { cli ->
        DialogoConfirmacionEliminar(
            titulo = "Eliminar cliente",
            mensaje = "¿Seguro que deseas eliminar a ${cli.nombre} (${cli.correo}) del padrón?",
            onConfirmar = {
                viewModel.eliminarCliente(cli.id)
                clienteAEliminar = null
            },
            onCancelar = { clienteAEliminar = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_clientes") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gestión de Clientes", style = MaterialTheme.typography.headlineSmall, color = WarmFlour)
                    Text("${clientes.size} cliente(s) en vista", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        if (estado.formularioExpandido) viewModel.cerrarFormulario() else viewModel.abrirFormularioNuevo()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (estado.formularioExpandido) "Cerrar" else "Nuevo")
                }
            }
        }

        item(key = "feedback_clientes") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicadorProgresoCard(visible = estado.cargando, mensaje = estado.mensajeCarga)
                AvisoEstadoAnimado(mensaje = estado.mensajeEstado, esError = estado.esError, onCerrar = viewModel::limpiarMensaje)
            }
        }

        item(key = "formulario_crud_cliente") {
            AnimatedVisibility(
                visible = estado.formularioExpandido,
                enter = fadeIn(tween(240)) + expandVertically(),
                exit = fadeOut(tween(200)) + shrinkVertically()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, EmberPrimary.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceHigh)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (estado.editandoId != null) "Editar Cliente" else "Registrar Nuevo Cliente",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldenAmber
                        )
                        OutlinedTextField(
                            value = estado.nombre,
                            onValueChange = viewModel::onNombreChange,
                            label = { Text("Nombre completo") },
                            isError = estado.errorNombre != null,
                            supportingText = { estado.errorNombre?.let { Text(it) } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = estado.correo,
                            onValueChange = viewModel::onCorreoChange,
                            label = { Text("Correo electrónico") },
                            isError = estado.errorCorreo != null,
                            supportingText = { estado.errorCorreo?.let { Text(it) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = estado.telefono,
                            onValueChange = viewModel::onTelefonoChange,
                            label = { Text("Teléfono") },
                            isError = estado.errorTelefono != null,
                            supportingText = { estado.errorTelefono?.let { Text(it) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = estado.direccion,
                            onValueChange = viewModel::onDireccionChange,
                            label = { Text("Dirección de despacho") },
                            isError = estado.errorDireccion != null,
                            supportingText = { estado.errorDireccion?.let { Text(it) } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = estado.preferenciasCompra,
                            onValueChange = viewModel::onPreferenciasChange,
                            label = { Text("Preferencias de compra") },
                            placeholder = { Text("Ej. Masa crocante, sin cebolla") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Categoría del cliente", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CategoriaCliente.entries.forEach { cat ->
                                FilterChip(
                                    selected = estado.categoriaFormulario == cat,
                                    onClick = { viewModel.onCategoriaFormChange(cat) },
                                    label = { Text(cat.etiqueta) }
                                )
                            }
                        }

                        Text("Masa favorita", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            TipoMasaFavorita.entries.forEach { masa ->
                                FilterChip(
                                    selected = estado.masaFavorita == masa,
                                    onClick = { viewModel.onMasaFavoritaChange(masa) },
                                    label = { Text(masa.etiqueta) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = viewModel::guardarCliente,
                                enabled = !estado.cargando && estado.formularioValido,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                            ) {
                                Text(if (estado.editandoId != null) "Guardar cambios" else "Registrar cliente")
                            }
                            OutlinedButton(onClick = viewModel::cerrarFormulario, shape = RoundedCornerShape(12.dp)) {
                                Text("Cancelar")
                            }
                        }
                    }
                }
            }
        }

        item(key = "filtros_clientes") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = estado.consulta,
                    onValueChange = viewModel::onConsultaChange,
                    placeholder = { Text("Buscar por nombre, correo, teléfono o preferencia...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = estado.categoriaFiltro == null,
                        onClick = { viewModel.onCategoriaFiltroChange(null) },
                        label = { Text("Todos") }
                    )
                    CategoriaCliente.entries.forEach { cat ->
                        FilterChip(
                            selected = estado.categoriaFiltro == cat,
                            onClick = { viewModel.onCategoriaFiltroChange(cat) },
                            label = { Text(cat.etiqueta) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Orden:", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
                    OrdenCliente.entries.forEach { ord ->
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

        if (clientes.isEmpty()) {
            item(key = "vacio_clientes") {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SurfaceContainer)) {
                    Text(
                        text = "No se encontraron clientes con los filtros seleccionados.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(clientes, key = { it.id }) { cli ->
                val (nombre, correo, telefono, direccion) = cli // Desestructuración posicional de Cliente
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, HairlineGlass, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(nombre, style = MaterialTheme.typography.titleMedium, color = WarmFlour)
                                    NapoliPillBadge(
                                        texto = cli.categoria.etiqueta,
                                        colorTexto = when (cli.categoria) {
                                            CategoriaCliente.VIP -> GoldenAmber
                                            CategoriaCliente.FRECUENTE -> WildBasilLight
                                            CategoriaCliente.NUEVO -> EmberPrimary
                                        }
                                    )
                                }
                                Text("$correo · $telefono", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                IconButton(onClick = { viewModel.cargarParaEdicion(cli) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar cliente", tint = GoldenAmber)
                                }
                                IconButton(onClick = { clienteAEliminar = cli }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar cliente", tint = ErrorLight)
                                }
                            }
                        }
                        Text("Dirección: $direccion", style = MaterialTheme.typography.bodySmall, color = WarmFlour)
                        Text(
                            text = "Masa: ${cli.masaFavorita.etiqueta} · Preferencias: ${cli.preferenciasCompra}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${cli.pedidosRealizados} pedido(s) registrados", style = MaterialTheme.typography.labelSmall, color = WildBasilLight)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onLlamarCliente(telefono) }, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Llamar", style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { onCrearPedidoParaCliente(cli.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
                                ) {
                                    Text("Pedir", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
