package com.example.pizzeriaeft.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.receiver.EstadoSistemaUi
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorContainerDark
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.ErrorSoftSurface
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasil
import com.example.pizzeriaeft.view.theme.WildBasilBg
import com.example.pizzeriaeft.view.theme.WildBasilLight

/**
 * Indicador de progreso animado con `Fade In / Fade Out`, combinando
 * `CircularProgressIndicator`, `LinearProgressIndicator` y mensaje contextual.
 */
@Composable
fun IndicadorProgresoCard(
    visible: Boolean,
    mensaje: String,
    modifier: Modifier = Modifier
) {
    var ultimoMensaje by remember { mutableStateOf("Procesando operación...") }
    if (mensaje.isNotBlank()) ultimoMensaje = mensaje

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + expandVertically(),
        exit = fadeOut(tween(200)) + shrinkVertically(),
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, EmberPrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceHigh)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = EmberPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ultimoMensaje,
                            style = MaterialTheme.typography.titleSmall,
                            color = WarmFlour
                        )
                        Text(
                            text = "Un momento, por favor...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = EmberPrimary,
                    trackColor = SurfaceContainer
                )
            }
        }
    }
}

/**
 * Canal visual único de retroalimentación (confirmación o error) con transición suave `Fade In / Fade Out`.
 */
@Composable
fun AvisoEstadoAnimado(
    mensaje: String,
    esError: Boolean,
    onCerrar: () -> Unit,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fondo = if (esError) ErrorSoftSurface else WildBasilBg
    val borde = if (esError) ErrorLight.copy(alpha = 0.55f) else WildBasil.copy(alpha = 0.8f)
    val colorTexto = if (esError) ErrorLight else WildBasilLight
    val icono = if (esError) Icons.Default.Warning else Icons.Default.CheckCircle

    AnimatedVisibility(
        visible = mensaje.isNotBlank(),
        enter = fadeIn(tween(260)) + expandVertically(),
        exit = fadeOut(tween(220)) + shrinkVertically(),
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, borde, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = fondo)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = icono,
                        contentDescription = if (esError) "Alerta de error" else "Confirmación",
                        tint = colorTexto,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorTexto,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onCerrar,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar aviso",
                            tint = colorTexto,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (!esError && textoAccion != null && onAccion != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onAccion,
                        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(textoAccion, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * Monitor reactivo en vivo del `BroadcastReceiver` (Wi-Fi / Modo Avión / Batería)
 * y del `PedidoNotificacionService`, con bitácora expandible mediante `AnimatedVisibility`.
 */
@Composable
fun BannerSistemaCard(
    estado: EstadoSistemaUi,
    onSincronizar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }
    val alertaActiva = estado.modoAvionActivo || estado.bateriaBaja

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (alertaActiva) GoldenAmber.copy(alpha = 0.6f) else HairlineGlass,
                RoundedCornerShape(16.dp)
            )
            .clickable { expandido = !expandido },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Monitor del sistema",
                        tint = if (alertaActiva) GoldenAmber else WildBasilLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (estado.modoAvionActivo) "Sin conexión · Modo Avión" else "Sincronización Activa",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (alertaActiva) GoldenAmber else WildBasilLight
                        )
                        Text(
                            text = estado.ultimoMensajeSistema,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSincronizar,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Sincronizar", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sync", style = MaterialTheme.typography.labelMedium)
                }
            }

            AnimatedVisibility(
                visible = expandido,
                enter = fadeIn(tween(240)) + expandVertically(),
                exit = fadeOut(tween(200)) + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Text(
                        text = "Última actividad: ${estado.ultimoMensajeServicio}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmberPrimary
                    )
                    if (estado.historialEventos.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        estado.historialEventos.take(4).forEach { linea ->
                            Text(
                                text = "• $linea",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Diálogo modal estándar para confirmar eliminaciones definitivas en todos los CRUD.
 */
@Composable
fun DialogoConfirmacionEliminar(
    titulo: String,
    mensaje: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        containerColor = SurfaceHigh,
        title = {
            Text(text = titulo, style = MaterialTheme.typography.titleLarge, color = WarmFlour)
        },
        text = {
            Text(text = mensaje, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorContainerDark)
            ) {
                Text("Eliminar", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text("Cancelar", color = GoldenAmber)
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun FeedbackAnimadoPreview() {
    PizzeriaEftTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IndicadorProgresoCard(visible = true, mensaje = "Registrando pedido en horno...")
            AvisoEstadoAnimado(
                mensaje = "Pedido #PIZ105 confirmado y notificado.",
                esError = false,
                onCerrar = {}
            )
            BannerSistemaCard(estado = EstadoSistemaUi(), onSincronizar = {})
        }
    }
}
