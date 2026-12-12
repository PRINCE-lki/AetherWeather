package com.aether.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import com.aether.weather.ui.theme.LocalAetherPalette

@Composable
fun RangeBar(
    start: Double,
    end: Double,
    weekMin: Double,
    weekMax: Double,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    val range = (weekMax - weekMin).coerceAtLeast(1.0)
    val startFraction = ((start - weekMin) / range).coerceIn(0.0, 1.0).toFloat()
    val endFraction = ((end - weekMin) / range).coerceIn(0.0, 1.0).toFloat()

    Canvas(modifier = modifier.fillMaxWidth()) {
        val radius = size.height / 2f
        drawRoundRect(
            color = palette.onBackground.copy(alpha = 0.09f),
            size = size,
            cornerRadius = CornerRadius(radius)
        )
        val x = size.width * startFraction
        val width = (size.width * (endFraction - startFraction)).coerceAtLeast(8f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(palette.accent, palette.warm),
                startX = x,
                endX = x + width
            ),
            topLeft = Offset(x, 0f),
            size = Size(width.coerceAtMost(size.width - x), size.height),
            cornerRadius = CornerRadius(radius)
        )
    }
}
