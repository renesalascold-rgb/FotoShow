package com.rene.fotoshow.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Amarillo = Color(0xFFFFD23F)
val Rojo = Color(0xFFE63946)
val Tinta = Color(0xFF111111)

private val colores = darkColorScheme(
    primary = Amarillo,
    onPrimary = Tinta,
    primaryContainer = Color(0xFF3A3220),
    onPrimaryContainer = Amarillo,
    secondary = Rojo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A1C20),
    onSecondaryContainer = Color(0xFFFFDADA),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF181818),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFCFCFCF),
    surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF262626)
)

@Composable
fun TemaFotoShow(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, content = contenido)
}
