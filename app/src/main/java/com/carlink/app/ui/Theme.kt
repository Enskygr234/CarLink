package com.carlink.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** CarLink renk paleti (tasarımdaki neon mavi tema). */
object C {
    val Bg = Color(0xFF03050B)
    val Bar = Color(0xFF060A14)
    val PanelTop = Color(0xFF0D1E4A)
    val PanelBottom = Color(0xFF060B1C)
    val Border = Color(0xFF3D7CFF)
    val Accent = Color(0xFF3D8BFF)
    val AccentSoft = Color(0xFF9CCBFF)
    val Text = Color(0xFFE8EEFF)
    val Sub = Color(0xFFC2D2F5)
    val Track = Color(0xFF1A3166)
    val Green = Color(0xFF22C55E)
    val GreenLight = Color(0xFF5EEA8C)
    val BlueLight = Color(0xFF5AB0FF)
    val BlueDeep = Color(0xFF1D4ED8)
}

/** Neon mavi kenarlı, içi koyu degrade kart. */
fun Modifier.neonCard(
    radius: Dp = 18.dp,
    glow: Float = 0.18f,
    borderColor: Color = C.Border,
    top: Color = C.PanelTop,
    bottom: Color = C.PanelBottom
): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .drawBehind {
            val r = radius.toPx()
            for (i in 1..4) {
                val g = i * 2.5.dp.toPx()
                drawRoundRect(
                    color = borderColor.copy(alpha = glow / i),
                    topLeft = Offset(-g, -g),
                    size = Size(size.width + 2 * g, size.height + 2 * g),
                    cornerRadius = CornerRadius(r + g),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }
        .clip(shape)
        .background(Brush.linearGradient(listOf(top, bottom)))
        .border(1.5.dp, borderColor, shape)
}
