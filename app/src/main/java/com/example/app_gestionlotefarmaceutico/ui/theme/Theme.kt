package com.example.app_gestionlotefarmaceutico.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta clara fija (sin modo oscuro ni dynamic color)
private val LightColors = lightColorScheme(
    primary = Color(0xFF5E7CEA),
    onPrimary = Color.White,

    secondary = Color(0xFF6AD2C9),
    onSecondary = Color.White,

    background = Color(0xFFEFF3F8),   // 👈 fondo general claro
    onBackground = Color(0xFF1F2A44),

    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F2A44),

    error = Color(0xFFB00020)
)

@Composable
fun AppGestionLoteFarmaceuticoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography
    ) {
        // Asegura que TODA la app tenga el fondo del tema
        Surface(color = LightColors.background) {
            content()
        }
    }
}
