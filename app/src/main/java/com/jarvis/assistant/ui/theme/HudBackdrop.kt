package com.jarvis.assistant.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Subtle HUD grid, radial glow and corner reticle drawn behind the home screen.
 */
@Composable
fun HudBackdrop(
    glowIntensity: Float = 0.12f,
    modifier: Modifier = Modifier
) {
    val palette = LocalJarvisPalette.current
    val gridStep = with(LocalDensity.current) { 44.dp.toPx() }
    val corner = with(LocalDensity.current) { 20.dp.toPx() }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(palette.background)

        val glow = Brush.radialGradient(
            colors = listOf(
                palette.glow.copy(alpha = (glowIntensity * 0.55f).coerceIn(0f, 0.4f)),
                Color.Transparent
            ),
            center = Offset(size.width / 2f, size.height * 0.44f),
            radius = maxOf(size.width, size.height) * 0.55f
        )
        drawRect(glow)

        var x = 0f
        while (x < size.width) {
            drawLine(palette.gridLine, Offset(x, 0f), Offset(x, size.height), 1f)
            x += gridStep
        }
        var y = 0f
        while (y < size.height) {
            drawLine(palette.gridLine, Offset(0f, y), Offset(size.width, y), 1f)
            y += gridStep
        }

        val reticleColor = palette.accent.copy(alpha = 0.28f)
        val inset = 14.dp.toPx()
        val segments = listOf(
            Triple(Offset(inset, inset + corner), Offset(inset, inset), Offset(inset + corner, inset)),
            Triple(Offset(size.width - inset - corner, inset), Offset(size.width - inset, inset), Offset(size.width - inset, inset + corner)),
            Triple(Offset(inset, size.height - inset - corner), Offset(inset, size.height - inset), Offset(inset + corner, size.height - inset)),
            Triple(Offset(size.width - inset - corner, size.height - inset), Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - corner))
        )
        segments.forEach { (a, b, c) ->
            drawLine(reticleColor, a, b, 1.5f)
            drawLine(reticleColor, b, c, 1.5f)
        }

        drawRect(
            color = reticleColor.copy(alpha = 0.35f),
            style = Stroke(width = 1f)
        )
    }
}
