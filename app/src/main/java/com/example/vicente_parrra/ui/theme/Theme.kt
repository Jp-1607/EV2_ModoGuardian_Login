package com.example.vicente_parrra.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object Espacio {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val tactil = 48.dp
    val linea = 1.dp
    val foco = 2.dp
    val sombra = 3.dp
}

private val Colores = darkColorScheme(
    primary = AzulBrillante,
    onPrimary = FondoOscuro,
    primaryContainer = AzulSuave,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AzulBrillante,
    onSecondary = Color.White,
    secondaryContainer = SuperficieElevada,
    onSecondaryContainer = TextoPrincipal,
    tertiary = Ambar,
    onTertiary = Color.Black,
    tertiaryContainer = AmbarFondo,
    onTertiaryContainer = Ambar,
    background = FondoOscuro,
    onBackground = TextoPrincipal,
    surface = SuperficieOscura,
    onSurface = TextoPrincipal,
    surfaceVariant = SuperficieElevada,
    onSurfaceVariant = TextoSecundario,
    surfaceTint = Color.Transparent,
    outline = BordeSutil,
    outlineVariant = BordeSutil,
    error = RojoError,
    onError = Color.White,
    errorContainer = RojoFondo,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun Vicente_parrraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, typography = Typography, shapes = Formas, content = content)
}

