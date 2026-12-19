package com.example.pizzeriaeft.view.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Esquema de colores Material Theme 3 oscuro basado en el diseño Stitch "Artisan Flame & Glass".
 */
private val PizzeriaDarkColorScheme = darkColorScheme(
    primary = EmberPrimary,
    onPrimary = Color.White,
    primaryContainer = EmberDeep,
    onPrimaryContainer = Color.White,
    secondary = GoldenAmber,
    onSecondary = OnAmberDark,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = Color.White,
    tertiary = WildBasilLight,
    onTertiary = OnBasilDark,
    tertiaryContainer = WildBasil,
    onTertiaryContainer = Color.White,
    background = ObsidianCanvas,
    onBackground = WarmFlour,
    surface = ObsidianCanvas,
    onSurface = WarmFlour,
    surfaceVariant = SurfaceHighest,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle,
    error = ErrorLight,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorLight
)

/**
 * Curvatura estándar de contenedores, campos y tarjetas (8dp, 16dp y 24dp).
 */
val PizzeriaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Tema raíz Material 3 de PizzeriaApp · Artisan Leña.
 * Debe envolver el contenido de cada Activity para propagar colores, tipografía y formas.
 */
@Composable
fun PizzeriaEftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PizzeriaDarkColorScheme,
        typography = PizzeriaTypography,
        shapes = PizzeriaShapes,
        content = content
    )
}

@Preview(showBackground = true)
@Composable
private fun PizzeriaThemePreview() {
    PizzeriaEftTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "PizzeriaApp · Artisan Leña",
                    style = MaterialTheme.typography.headlineSmall
                )
                Card {
                    Text(
                        text = "Superficie Material 3 con paleta Stitch",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Button(onClick = {}) {
                    Text("Acción Principal")
                }
            }
        }
    }
}
