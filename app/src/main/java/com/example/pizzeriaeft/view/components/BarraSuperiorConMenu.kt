package com.example.pizzeriaeft.view.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.R
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.OutlineSubtle
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceLow
import com.example.pizzeriaeft.view.theme.WarmFlour

/** Opción navegable del menú desplegable superior. */
data class OpcionMenuSuperior(
    val ruta: String,
    val titulo: String,
    val icono: ImageVector
)

/**
 * Barra superior Material 3 reutilizable con logotipo vectorial `ic_logo_pizzeria`,
 * botón de actualización y `DropdownMenu` interactivo con íconos representativos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperiorConMenu(
    titulo: String,
    subtitulo: String,
    rutaActual: String,
    opciones: List<OpcionMenuSuperior>,
    onSeleccionarRuta: (String) -> Unit,
    onActualizar: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    var menuAbierto by remember { mutableStateOf(false) }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = SurfaceLow,
            titleContentColor = WarmFlour
        ),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_logo_pizzeria),
                    contentDescription = "Logotipo PizzeriaApp Artisan Leña",
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onActualizar) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar resumen",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
            Box {
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Abrir menú de navegación",
                        tint = EmberPrimary
                    )
                }
                DropdownMenu(
                    expanded = menuAbierto,
                    onDismissRequest = { menuAbierto = false },
                    containerColor = SurfaceHigh
                ) {
                    opciones.forEach { opcion ->
                        val activa = opcion.ruta == rutaActual
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = opcion.titulo,
                                    color = if (activa) EmberPrimary else WarmFlour
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = opcion.icono,
                                    contentDescription = opcion.titulo,
                                    tint = if (activa) EmberPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = if (activa) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Sección activa",
                                        tint = EmberPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                menuAbierto = false
                                onSeleccionarRuta(opcion.ruta)
                            }
                        )
                    }
                    HorizontalDivider(color = OutlineSubtle)
                    DropdownMenuItem(
                        text = { Text("Cerrar sesión", color = ErrorLight) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Cerrar sesión",
                                tint = ErrorLight
                            )
                        },
                        onClick = {
                            menuAbierto = false
                            onCerrarSesion()
                        }
                    )
                }
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun BarraSuperiorPreview() {
    PizzeriaEftTheme {
        BarraSuperiorConMenu(
            titulo = "PizzeriaApp · Artisan Leña",
            subtitulo = "Panel Personal Autorizado",
            rutaActual = "inicio",
            opciones = emptyList(),
            onSeleccionarRuta = {},
            onActualizar = {},
            onCerrarSesion = {}
        )
    }
}
