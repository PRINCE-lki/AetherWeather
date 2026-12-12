package com.aether.weather.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalReduceMotion

@Composable
fun rememberShimmer(): State<Float> {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        return androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableFloatStateOf(0.4f)
        }
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_500, easing = LinearEasing)),
        label = "shimmerPhase"
    )
}

@Composable
fun SkeletonBox(
    phase: State<Float>,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    val palette = LocalAetherPalette.current
    val base = palette.onBackground.copy(alpha = if (palette.isDark) 0.08f else 0.07f)
    val highlight = palette.onBackground.copy(alpha = if (palette.isDark) 0.15f else 0.13f)

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val travel = size.width * 2.2f
                val startX = -size.width + travel * phase.value
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(base, highlight, base),
                        start = Offset(startX, 0f),
                        end = Offset(startX + size.width, size.height)
                    )
                )
            }
    )
}
