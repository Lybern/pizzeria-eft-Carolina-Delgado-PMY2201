package com.example.pizzeriaeft.view.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.pizzeriaeft.R
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.ImagenPizzaKey
import com.example.pizzeriaeft.view.theme.EmberDeep
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.EmberSoft
import com.example.pizzeriaeft.view.theme.ErrorContainerDark
import com.example.pizzeriaeft.view.theme.ErrorLight
import com.example.pizzeriaeft.view.theme.GoldenAmber
import com.example.pizzeriaeft.view.theme.SurfaceHighest
import com.example.pizzeriaeft.view.theme.WildBasil
import com.example.pizzeriaeft.view.theme.WildBasilLight

/**
 * Resuelve el recurso `.webp` optimizado correspondiente a cada [ImagenPizzaKey] del dominio.
 */
@DrawableRes
fun ImagenPizzaKey.aDrawableRes(): Int = when (this) {
    ImagenPizzaKey.MARGHERITA -> R.drawable.pizza_margherita
    ImagenPizzaKey.QUATTRO_FORMAGGI -> R.drawable.pizza_quattro_formaggi
    ImagenPizzaKey.DIAVOLA -> R.drawable.pizza_diavola
    ImagenPizzaKey.PROSCIUTTO -> R.drawable.pizza_prosciutto
    ImagenPizzaKey.WELCOME -> R.drawable.pizza_welcome
}

/**
 * Reproduce la animación vectorial Lottie desde `res/raw/anim_pizza_horno.json`
 * con consumo mínimo de memoria y sin dependencias de red.
 */
@Composable
fun AnimacionHornoLottie(
    modifier: Modifier = Modifier
) {
    val composicion by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.anim_pizza_horno)
    )
    val progreso by animateLottieCompositionAsState(
        composition = composicion,
        iterations = LottieConstants.IterateForever
    )
    LottieAnimation(
        composition = composicion,
        progress = { progreso },
        modifier = modifier
    )
}

/**
 * Insignia tipo cápsula del sistema de diseño Stitch ("Artisan Flame & Glass").
 */
@Composable
fun StitchPillBadge(
    texto: String,
    fondo: Color = SurfaceHighest,
    colorTexto: Color = GoldenAmber,
    colorBorde: Color = colorTexto.copy(alpha = 0.35f),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(fondo, RoundedCornerShape(50))
            .border(1.dp, colorBorde, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colorTexto
        )
    }
}

/** Colores semánticos de cada etapa de [EstadoPedido]. */
fun coloresEstadoPedido(estado: EstadoPedido): Pair<Color, Color> = when (estado) {
    EstadoPedido.EN_PREPARACION -> EmberDeep.copy(alpha = 0.25f) to EmberSoft
    EstadoPedido.LISTO -> GoldenAmber.copy(alpha = 0.22f) to GoldenAmber
    EstadoPedido.EN_CAMINO -> EmberPrimary.copy(alpha = 0.28f) to EmberPrimary
    EstadoPedido.ENTREGADO -> WildBasil.copy(alpha = 0.35f) to WildBasilLight
    EstadoPedido.CANCELADO -> ErrorContainerDark.copy(alpha = 0.45f) to ErrorLight
}
