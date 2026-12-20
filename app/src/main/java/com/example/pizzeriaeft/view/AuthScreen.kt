package com.example.pizzeriaeft.view

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaeft.R
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.util.NivelSeguridadContrasenia
import com.example.pizzeriaeft.view.components.AvisoEstadoAnimado
import com.example.pizzeriaeft.view.components.IndicadorProgresoCard
import com.example.pizzeriaeft.view.components.StitchPillBadge
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.HairlineGlass
import com.example.pizzeriaeft.view.theme.ObsidianCanvas
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.view.theme.SurfaceContainer
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceHighest
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.view.theme.WildBasilBg
import com.example.pizzeriaeft.view.theme.WildBasilLight
import com.example.pizzeriaeft.viewmodel.AuthUiState
import com.example.pizzeriaeft.viewmodel.AuthViewModel
import com.example.pizzeriaeft.viewmodel.ModoAuth

/**
 * Pantalla de acceso seguro con estética "Artisan Flame & Glass":
 * - Inicio de sesión para Personal Autorizado y Clientes.
 * - Registro de nuevos clientes con medidor de seguridad y elección de masa favorita.
 * - Recuperación completa de contraseña en 3 etapas con código OTP de 6 dígitos.
 */
@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onOtpEmitido: (correo: String, codigo: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by viewModel.uiState.collectAsState()
    AuthScreenContent(
        estado = estado,
        onCambiarModo = viewModel::cambiarModo,
        onNombreChange = viewModel::onNombreChange,
        onCorreoChange = viewModel::onCorreoChange,
        onTelefonoChange = viewModel::onTelefonoChange,
        onDireccionChange = viewModel::onDireccionChange,
        onPreferenciasChange = viewModel::onPreferenciasChange,
        onMasaChange = viewModel::onMasaFavoritaChange,
        onContraseniaChange = viewModel::onContraseniaChange,
        onConfirmacionChange = viewModel::onConfirmacionChange,
        onCodigoOtpChange = viewModel::onCodigoOtpChange,
        onAlternarClave = viewModel::alternarVisibilidadContrasenia,
        onDemoPersonal = viewModel::rellenarDemoPersonal,
        onDemoCliente = viewModel::rellenarDemoCliente,
        onIniciarSesion = { viewModel.iniciarSesion() },
        onRegistrarCliente = { viewModel.registrarCliente() },
        onSolicitarOtp = { viewModel.solicitarCodigoRecuperacion(onOtpEmitido) },
        onVerificarOtp = viewModel::verificarCodigoRecuperacion,
        onRestablecerClave = viewModel::restablecerContrasenia,
        onLimpiarMensaje = viewModel::limpiarMensaje,
        modifier = modifier
    )
}

@Composable
internal fun AuthScreenContent(
    estado: AuthUiState,
    onCambiarModo: (ModoAuth) -> Unit,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onDireccionChange: (String) -> Unit,
    onPreferenciasChange: (String) -> Unit,
    onMasaChange: (TipoMasaFavorita) -> Unit,
    onContraseniaChange: (String) -> Unit,
    onConfirmacionChange: (String) -> Unit,
    onCodigoOtpChange: (String) -> Unit,
    onAlternarClave: () -> Unit,
    onDemoPersonal: () -> Unit,
    onDemoCliente: () -> Unit,
    onIniciarSesion: () -> Unit,
    onRegistrarCliente: () -> Unit,
    onSolicitarOtp: () -> Unit,
    onVerificarOtp: () -> Unit,
    onRestablecerClave: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    val alphaEntrada by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "fade_in_auth"
    )
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .systemBarsPadding()
            .alpha(alphaEntrada)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StitchPillBadge(
            texto = "HORNO DE LEÑA 480° · MASA MADRE 48H",
            fondo = GoldenAmber.copy(alpha = 0.14f),
            colorTexto = GoldenAmber
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .size(112.dp)
                .background(
                    Brush.radialGradient(listOf(EmberPrimary.copy(alpha = 0.35f), Color.Transparent)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.pizza_margherita),
                contentDescription = "Pizza Napolitana Artisan Leña",
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .border(2.dp, GoldenAmber.copy(alpha = 0.6f), CircleShape),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("PizzeriaApp · Artisan Leña", style = MaterialTheme.typography.headlineMedium, color = WarmFlour)
        Text(
            text = "Bienvenidos a la mejor pizzería de la ciudad",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))
        IndicadorProgresoCard(visible = estado.cargando, mensaje = estado.mensajeCarga)
        AvisoEstadoAnimado(
            mensaje = estado.mensajeEstado,
            esError = estado.esError,
            onCerrar = onLimpiarMensaje,
            modifier = Modifier.padding(top = 6.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HairlineGlass, RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
        ) {
            Crossfade(
                targetState = estado.modo,
                animationSpec = tween(260),
                label = "modo_auth_crossfade"
            ) { modo ->
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (modo) {
                        ModoAuth.LOGIN -> FormularioLogin(
                            estado = estado,
                            onCorreoChange = onCorreoChange,
                            onContraseniaChange = onContraseniaChange,
                            onAlternarClave = onAlternarClave,
                            onDemoPersonal = onDemoPersonal,
                            onDemoCliente = onDemoCliente,
                            onIniciarSesion = onIniciarSesion,
                            onIrRecuperar = { onCambiarModo(ModoAuth.RECUPERAR_CORREO) },
                            onIrRegistro = { onCambiarModo(ModoAuth.REGISTRO) }
                        )

                        ModoAuth.REGISTRO -> FormularioRegistroCliente(
                            estado = estado,
                            onNombreChange = onNombreChange,
                            onCorreoChange = onCorreoChange,
                            onTelefonoChange = onTelefonoChange,
                            onDireccionChange = onDireccionChange,
                            onPreferenciasChange = onPreferenciasChange,
                            onMasaChange = onMasaChange,
                            onContraseniaChange = onContraseniaChange,
                            onConfirmacionChange = onConfirmacionChange,
                            onAlternarClave = onAlternarClave,
                            onRegistrarCliente = onRegistrarCliente,
                            onVolverLogin = { onCambiarModo(ModoAuth.LOGIN) }
                        )

                        ModoAuth.RECUPERAR_CORREO -> PasoRecuperarCorreo(
                            estado = estado,
                            onCorreoChange = onCorreoChange,
                            onSolicitarOtp = onSolicitarOtp,
                            onVolverLogin = { onCambiarModo(ModoAuth.LOGIN) }
                        )

                        ModoAuth.RECUPERAR_CODIGO -> PasoVerificarOtp(
                            estado = estado,
                            onCodigoOtpChange = onCodigoOtpChange,
                            onVerificarOtp = onVerificarOtp,
                            onReenviarOtp = onSolicitarOtp,
                            onVolverLogin = { onCambiarModo(ModoAuth.LOGIN) }
                        )

                        ModoAuth.RECUPERAR_NUEVA_CLAVE -> PasoNuevaContrasenia(
                            estado = estado,
                            onContraseniaChange = onContraseniaChange,
                            onConfirmacionChange = onConfirmacionChange,
                            onAlternarClave = onAlternarClave,
                            onRestablecerClave = onRestablecerClave,
                            onVolverLogin = { onCambiarModo(ModoAuth.LOGIN) }
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun FormularioLogin(
    estado: AuthUiState,
    onCorreoChange: (String) -> Unit,
    onContraseniaChange: (String) -> Unit,
    onAlternarClave: () -> Unit,
    onDemoPersonal: () -> Unit,
    onDemoCliente: () -> Unit,
    onIniciarSesion: () -> Unit,
    onIrRecuperar: () -> Unit,
    onIrRegistro: () -> Unit
) {
    Text("Iniciar Sesión Segura", style = MaterialTheme.typography.titleLarge, color = WarmFlour)
    Text(
        text = "Acceso diferenciado para Personal Autorizado y Clientes con cifrado SHA-256 + salt.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedTextField(
        value = estado.correo,
        onValueChange = onCorreoChange,
        label = { Text("Correo electrónico") },
        placeholder = { Text("admin@pizzeria.cl") },
        isError = estado.errorCorreo != null,
        supportingText = { estado.errorCorreo?.let { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = estado.contrasenia,
        onValueChange = onContraseniaChange,
        label = { Text("Contraseña") },
        singleLine = true,
        visualTransformation = if (estado.mostrarContrasenia) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = onAlternarClave) {
                Text(if (estado.mostrarContrasenia) "Ocultar" else "Ver", style = MaterialTheme.typography.labelSmall)
            }
        },
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = onIniciarSesion,
        enabled = !estado.cargando && estado.loginValido,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
    ) {
        Text("Ingresar a la Plataforma →", style = MaterialTheme.typography.labelLarge)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(onClick = onIrRecuperar) {
            Text("¿Olvidaste tu contraseña?", color = GoldenAmber, style = MaterialTheme.typography.labelMedium)
        }
        TextButton(onClick = onIrRegistro) {
            Text("Registrarme", color = EmberPrimary, style = MaterialTheme.typography.labelMedium)
        }
    }

    Text(
        text = "Accesos rápidos de prueba:",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = onDemoPersonal, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
            Text("Personal", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(onClick = onDemoCliente, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
            Text("Cliente VIP", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun FormularioRegistroCliente(
    estado: AuthUiState,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onDireccionChange: (String) -> Unit,
    onPreferenciasChange: (String) -> Unit,
    onMasaChange: (TipoMasaFavorita) -> Unit,
    onContraseniaChange: (String) -> Unit,
    onConfirmacionChange: (String) -> Unit,
    onAlternarClave: () -> Unit,
    onRegistrarCliente: () -> Unit,
    onVolverLogin: () -> Unit
) {
    Text("Crear Cuenta de Cliente", style = MaterialTheme.typography.titleLarge, color = WarmFlour)
    OutlinedTextField(
        value = estado.nombre,
        onValueChange = onNombreChange,
        label = { Text("Nombre completo") },
        isError = estado.errorNombre != null,
        supportingText = { estado.errorNombre?.let { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = estado.correo,
        onValueChange = onCorreoChange,
        label = { Text("Correo electrónico") },
        isError = estado.errorCorreo != null,
        supportingText = { estado.errorCorreo?.let { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = estado.telefono,
        onValueChange = onTelefonoChange,
        label = { Text("Teléfono móvil") },
        placeholder = { Text("987654321") },
        isError = estado.errorTelefono != null,
        supportingText = { estado.errorTelefono?.let { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = estado.direccion,
        onValueChange = onDireccionChange,
        label = { Text("Dirección de entrega") },
        isError = estado.errorDireccion != null,
        supportingText = { estado.errorDireccion?.let { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = estado.preferenciasCompra,
        onValueChange = onPreferenciasChange,
        label = { Text("Preferencias de compra (opcional)") },
        placeholder = { Text("Ej. Sin cebolla, extra albahaca") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Text("MASA FAVORITA", style = MaterialTheme.typography.labelSmall, color = GoldenAmber)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TipoMasaFavorita.entries.forEach { masa ->
            val seleccionada = estado.masaFavorita == masa
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (seleccionada) EmberPrimary else SurfaceHighest, RoundedCornerShape(10.dp))
                    .clickable { onMasaChange(masa) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = masa.etiqueta,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (seleccionada) Color.White else WarmFlour,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    OutlinedTextField(
        value = estado.contrasenia,
        onValueChange = onContraseniaChange,
        label = { Text("Contraseña segura") },
        isError = estado.errorContraseniaRegistro != null,
        supportingText = { estado.errorContraseniaRegistro?.let { Text(it) } },
        singleLine = true,
        visualTransformation = if (estado.mostrarContrasenia) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = onAlternarClave) {
                Text(if (estado.mostrarContrasenia) "Ocultar" else "Ver", style = MaterialTheme.typography.labelSmall)
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    BarraFortalezaContrasenia(estado.fortalezaContrasenia)

    OutlinedTextField(
        value = estado.confirmacionContrasenia,
        onValueChange = onConfirmacionChange,
        label = { Text("Confirmar contraseña") },
        isError = estado.errorConfirmacion != null,
        supportingText = { estado.errorConfirmacion?.let { Text(it) } },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = onRegistrarCliente,
        enabled = !estado.cargando && estado.registroValido,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
    ) {
        Text("Registrarme y Pedir →", style = MaterialTheme.typography.labelLarge)
    }
    TextButton(onClick = onVolverLogin, modifier = Modifier.fillMaxWidth()) {
        Text("← Ya tengo cuenta · Volver al login", color = GoldenAmber)
    }
}

@Composable
private fun PasoRecuperarCorreo(
    estado: AuthUiState,
    onCorreoChange: (String) -> Unit,
    onSolicitarOtp: () -> Unit,
    onVolverLogin: () -> Unit
) {
    StitchPillBadge(texto = "RECUPERACIÓN · PASO 1 DE 3", colorTexto = GoldenAmber)
    Text("Restablecer Contraseña", style = MaterialTheme.typography.titleLarge, color = WarmFlour)
    Text(
        text = "Ingresa tu correo registrado. Emitiremos un código temporal de 6 dígitos mediante notificación segura.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedTextField(
        value = estado.correo,
        onValueChange = onCorreoChange,
        label = { Text("Correo electrónico registrado") },
        isError = estado.errorCorreo != null,
        supportingText = { estado.errorCorreo?.let { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth()
    )
    Button(
        onClick = onSolicitarOtp,
        enabled = !estado.cargando && estado.correo.isNotBlank() && estado.errorCorreo == null,
        modifier = Modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
    ) {
        Text("Enviar código de verificación", style = MaterialTheme.typography.labelLarge)
    }
    TextButton(onClick = onVolverLogin, modifier = Modifier.fillMaxWidth()) {
        Text("← Volver al inicio de sesión", color = GoldenAmber)
    }
}

@Composable
private fun PasoVerificarOtp(
    estado: AuthUiState,
    onCodigoOtpChange: (String) -> Unit,
    onVerificarOtp: () -> Unit,
    onReenviarOtp: () -> Unit,
    onVolverLogin: () -> Unit
) {
    StitchPillBadge(texto = "RECUPERACIÓN · PASO 2 DE 3", colorTexto = GoldenAmber)
    Text("Verificar Código OTP", style = MaterialTheme.typography.titleLarge, color = WarmFlour)
    Text(
        text = "Ingresa los 6 dígitos enviados a ${estado.correoEnmascarado}.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    estado.codigoOtpEmitidoDemo?.let { otp ->
        Card(
            colors = CardDefaults.cardColors(containerColor = WildBasilBg),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Código temporal emitido (notificación Android): $otp",
                style = MaterialTheme.typography.labelMedium,
                color = WildBasilLight,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    OutlinedTextField(
        value = estado.codigoOtpIngresado,
        onValueChange = onCodigoOtpChange,
        label = { Text("Código de 6 dígitos") },
        isError = estado.errorOtp != null,
        supportingText = { estado.errorOtp?.let { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
    Button(
        onClick = onVerificarOtp,
        enabled = !estado.cargando && estado.codigoOtpIngresado.length == 6,
        modifier = Modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
    ) {
        Text("Validar código →", style = MaterialTheme.typography.labelLarge)
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onReenviarOtp) { Text("Reenviar código", color = GoldenAmber) }
        TextButton(onClick = onVolverLogin) { Text("Cancelar", color = ErrorLight) }
    }
}

@Composable
private fun PasoNuevaContrasenia(
    estado: AuthUiState,
    onContraseniaChange: (String) -> Unit,
    onConfirmacionChange: (String) -> Unit,
    onAlternarClave: () -> Unit,
    onRestablecerClave: () -> Unit,
    onVolverLogin: () -> Unit
) {
    StitchPillBadge(texto = "RECUPERACIÓN · PASO 3 DE 3", colorTexto = WildBasilLight)
    Text("Nueva Contraseña", style = MaterialTheme.typography.titleLarge, color = WarmFlour)
    OutlinedTextField(
        value = estado.contrasenia,
        onValueChange = onContraseniaChange,
        label = { Text("Nueva contraseña") },
        isError = estado.errorContraseniaRegistro != null,
        supportingText = { estado.errorContraseniaRegistro?.let { Text(it) } },
        singleLine = true,
        visualTransformation = if (estado.mostrarContrasenia) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = onAlternarClave) {
                Text(if (estado.mostrarContrasenia) "Ocultar" else "Ver", style = MaterialTheme.typography.labelSmall)
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    BarraFortalezaContrasenia(estado.fortalezaContrasenia)

    OutlinedTextField(
        value = estado.confirmacionContrasenia,
        onValueChange = onConfirmacionChange,
        label = { Text("Confirmar nueva contraseña") },
        isError = estado.errorConfirmacion != null,
        supportingText = { estado.errorConfirmacion?.let { Text(it) } },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
    )
    Button(
        onClick = onRestablecerClave,
        enabled = !estado.cargando && estado.errorContraseniaRegistro == null &&
            estado.errorConfirmacion == null && estado.contrasenia.isNotBlank() && estado.confirmacionContrasenia.isNotBlank(),
        modifier = Modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary)
    ) {
        Text("Guardar nueva contraseña", style = MaterialTheme.typography.labelLarge)
    }
    TextButton(onClick = onVolverLogin, modifier = Modifier.fillMaxWidth()) {
        Text("Cancelar", color = ErrorLight)
    }
}

@Composable
private fun BarraFortalezaContrasenia(nivel: NivelSeguridadContrasenia) {
    val colorBarra = when (nivel) {
        NivelSeguridadContrasenia.VACIA -> SurfaceHighest
        NivelSeguridadContrasenia.DEBIL -> ErrorLight
        NivelSeguridadContrasenia.MEDIA -> GoldenAmber
        NivelSeguridadContrasenia.ALTA -> EmberPrimary
        NivelSeguridadContrasenia.OPTIMA -> WildBasilLight
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Fortaleza", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(nivel.etiqueta, style = MaterialTheme.typography.labelSmall, color = colorBarra)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            if (idx < nivel.nivelBarras) colorBarra else SurfaceHigh,
                            RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AuthScreenPreview() {
    PizzeriaEftTheme {
        AuthScreenContent(
            estado = AuthUiState(correo = "admin@pizzeria.cl"),
            onCambiarModo = {},
            onNombreChange = {},
            onCorreoChange = {},
            onTelefonoChange = {},
            onDireccionChange = {},
            onPreferenciasChange = {},
            onMasaChange = {},
            onContraseniaChange = {},
            onConfirmacionChange = {},
            onCodigoOtpChange = {},
            onAlternarClave = {},
            onDemoPersonal = {},
            onDemoCliente = {},
            onIniciarSesion = {},
            onRegistrarCliente = {},
            onSolicitarOtp = {},
            onVerificarOtp = {},
            onRestablecerClave = {},
            onLimpiarMensaje = {}
        )
    }
}
