package com.example.app_gestionlotefarmaceutico.ui.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Paleta clara tipo neumorphism */
object NeuColors {
    val bg       = Color(0xFFEFF3F8)   // fondo base claro
    val light    = Color(0xFFFFFFFF)   // highlight (arriba-izq)
    val dark     = Color(0xFFB8C2D1)   // sombra (abajo-der)
    val primary  = Color(0xFF5E7CEA)   // azul acento
    val text     = Color(0xFF1F2A44)   // texto principal
    val subtext  = Color(0xFF6B778E)
}

/** Aplicar doble sombra suave con fondo redondeado (neumorphism) */
fun Modifier.neuSurface(
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    bg: Color = NeuColors.bg,
    shadow: Dp = 10.dp
): Modifier = this
    .shadow(
        shadow,
        shape = shape,
        ambientColor = NeuColors.dark.copy(alpha = .55f),
        spotColor = NeuColors.dark.copy(alpha = .55f),
        clip = false
    )
    .shadow(
        shadow,
        shape = shape,
        ambientColor = NeuColors.light.copy(alpha = .9f),
        spotColor = NeuColors.light.copy(alpha = .9f),
        clip = false
    )
    .background(bg, shape)

/** Card neumorfista genérica */
@Composable
fun NeuCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    bg: Color = NeuColors.bg,
    shadow: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.neuSurface(shape, bg, shadow).padding(contentPadding),
        content = content
    )
}

/** Botón estilo neumorphism (elevado) */
@Composable
fun NeuButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    bg: Color = NeuColors.bg,
    tint: Color = NeuColors.primary,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val tintAnim by animateColorAsState(
        if (pressed) tint.copy(alpha = .7f) else tint,
        label = "tint"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(shape)
            .neuSurface(shape = shape, bg = bg, shadow = if (pressed) 4.dp else 10.dp)
            // Usamos ripple por defecto de Material (no pasamos 'indication')
            .clickable(interactionSource = src, indication = null) { onClick() }
            .padding(vertical = 14.dp, horizontal = 16.dp)
            .fillMaxWidth()
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tintAnim, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, color = tintAnim, style = MaterialTheme.typography.titleSmall)
    }
}

/** Botón contorneado plano */
@Composable
fun NeuOutlineButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    onClick: () -> Unit
) {
    NeuButton(
        text = text,
        icon = icon,
        shape = shape,
        onClick = onClick,
        // un poquito más plano
        bg = NeuColors.bg,
        tint = NeuColors.text
    )
}

/** Chip de estado (píldora) */
@Composable
fun NeuChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(50)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = .12f), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = color, style = MaterialTheme.typography.labelSmall)
    }
}
