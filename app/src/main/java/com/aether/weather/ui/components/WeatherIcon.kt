package com.aether.weather.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State as RuntimeState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.Sky
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hand-drawn, animated weather artwork. Everything is rendered with Compose Canvas, so it scales
 * crisply, follows the current palette, and needs no image assets.
 */
@Composable
fun AnimatedWeatherIcon(
    sky: Sky,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val palette = LocalAetherPalette.current
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "weatherArtwork")
    val animatedProgress: RuntimeState<Float> = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "weatherPhase"
    )
    val staticProgress = remember { mutableFloatStateOf(0.42f) }
    val progress: RuntimeState<Float> =
        if (animated && !reduceMotion) animatedProgress else staticProgress

    val warm = palette.warm
    val accent = palette.accent
    val secondary = palette.accentSecondary
    val light = if (palette.isDark) Color.White else Color(0xFFF4FAFF)

    Canvas(modifier = modifier) {
        val unit = size.minDimension / 100f
        val center = Offset(size.width / 2f, size.height / 2f)
        val phase = progress.value

        // Ambient glow behind the whole illustration.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.52f
            ),
            radius = size.minDimension * 0.52f,
            center = center
        )

        when (sky) {
            Sky.CLEAR -> if (isDay) {
                drawSun(
                    center = Offset(size.width * 0.52f, size.height * 0.45f),
                    radius = 18f * unit,
                    phase = phase,
                    sun = warm,
                    ray = warm,
                    glow = warm
                )
            } else {
                drawNight(
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    unit = unit,
                    phase = phase,
                    moon = secondary,
                    glow = accent
                )
            }
            Sky.PARTLY_CLOUDY -> {
                drawSun(
                    center = Offset(size.width * 0.38f, size.height * 0.35f),
                    radius = 13f * unit,
                    phase = phase,
                    sun = warm,
                    ray = warm,
                    glow = warm,
                    rays = 8
                )
                if (!isDay) {
                    drawStars(size, unit, phase, accent)
                }
                drawCloud(
                    center = Offset(
                        size.width * 0.55f + sin(phase * 2 * PI).toFloat() * 2.2f * unit,
                        size.height * 0.62f
                    ),
                    unit = unit,
                    scale = 1.02f,
                    color = light.copy(alpha = 0.96f),
                    shade = accent.copy(alpha = 0.28f)
                )
            }
            Sky.CLOUDY -> {
                drawCloud(
                    center = Offset(
                        size.width * 0.42f + sin(phase * 2 * PI).toFloat() * 3f * unit,
                        size.height * 0.4f
                    ),
                    unit = unit,
                    scale = 0.78f,
                    color = light.copy(alpha = 0.34f),
                    shade = accent.copy(alpha = 0.16f)
                )
                drawCloud(
                    center = Offset(
                        size.width * 0.58f + sin(phase * 2 * PI + 1.7f).toFloat() * 2.5f * unit,
                        size.height * 0.6f
                    ),
                    unit = unit,
                    scale = 1.06f,
                    color = light.copy(alpha = 0.94f),
                    shade = accent.copy(alpha = 0.3f)
                )
            }
            Sky.FOG -> {
                drawCloud(
                    center = Offset(
                        size.width * 0.5f + sin(phase * 2 * PI).toFloat() * 2f * unit,
                        size.height * 0.48f
                    ),
                    unit = unit,
                    scale = 1f,
                    color = light.copy(alpha = 0.82f),
                    shade = accent.copy(alpha = 0.24f)
                )
                repeat(3) { index ->
                    val lineWidth = (44f - index * 7f) * unit
                    val offset = sin(phase * 2 * PI + index * 1.2f).toFloat() * 3f * unit
                    drawLine(
                        color = light.copy(alpha = 0.28f + index * 0.08f),
                        start = Offset(
                            size.width * 0.5f - lineWidth / 2f + offset,
                            size.height * (0.7f + index * 0.075f)
                        ),
                        end = Offset(
                            size.width * 0.5f + lineWidth / 2f + offset,
                            size.height * (0.7f + index * 0.075f)
                        ),
                        strokeWidth = 2.2f * unit,
                        cap = StrokeCap.Round
                    )
                }
            }
            Sky.RAIN -> {
                drawCloud(
                    center = Offset(
                        size.width * 0.5f + sin(phase * 2 * PI).toFloat() * 2f * unit,
                        size.height * 0.43f
                    ),
                    unit = unit,
                    scale = 1.02f,
                    color = light.copy(alpha = 0.92f),
                    shade = accent.copy(alpha = 0.28f)
                )
                repeat(5) { index ->
                    val yProgress = ((phase * 1.25f + index * 0.22f) % 1f)
                    val y = size.height * (0.58f + yProgress * 0.33f)
                    val x = size.width * (0.32f + index * 0.09f) + sin(phase * 2 * PI + index).toFloat() * 1.5f * unit
                    drawLine(
                        color = accent.copy(alpha = 0.82f - yProgress * 0.5f),
                        start = Offset(x, y),
                        end = Offset(x - 1.6f * unit, y + 8f * unit),
                        strokeWidth = 2.1f * unit,
                        cap = StrokeCap.Round
                    )
                }
            }
            Sky.SNOW -> {
                drawCloud(
                    center = Offset(
                        size.width * 0.5f + sin(phase * 2 * PI).toFloat() * 2f * unit,
                        size.height * 0.43f
                    ),
                    unit = unit,
                    scale = 1.02f,
                    color = light.copy(alpha = 0.94f),
                    shade = accent.copy(alpha = 0.24f)
                )
                repeat(5) { index ->
                    val yProgress = ((phase * 0.55f + index * 0.2f) % 1f)
                    val y = size.height * (0.57f + yProgress * 0.34f)
                    val x = size.width * (0.31f + index * 0.095f) +
                        sin(phase * 2 * PI + index * 1.7f).toFloat() * 3f * unit
                    drawSnowflake(
                        center = Offset(x, y),
                        radius = 2.6f * unit,
                        color = light.copy(alpha = 0.88f - yProgress * 0.35f),
                        rotation = phase * 180f + index * 24f,
                        stroke = 0.9f * unit
                    )
                }
            }
            Sky.THUNDER -> {
                drawCloud(
                    center = Offset(
                        size.width * 0.5f + sin(phase * 2 * PI).toFloat() * 1.4f * unit,
                        size.height * 0.42f
                    ),
                    unit = unit,
                    scale = 1.04f,
                    color = light.copy(alpha = 0.88f),
                    shade = secondary.copy(alpha = 0.25f)
                )
                val flash = (0.45f + 0.55f * ((sin(phase * 4 * PI).toFloat() + 1f) / 2f))
                val bolt = Path().apply {
                    moveTo(size.width * 0.52f, size.height * 0.53f)
                    lineTo(size.width * 0.44f, size.height * 0.68f)
                    lineTo(size.width * 0.51f, size.height * 0.68f)
                    lineTo(size.width * 0.46f, size.height * 0.82f)
                    lineTo(size.width * 0.61f, size.height * 0.63f)
                    lineTo(size.width * 0.53f, size.height * 0.63f)
                    lineTo(size.width * 0.58f, size.height * 0.53f)
                    close()
                }
                drawPath(bolt, color = secondary.copy(alpha = 0.14f * flash), blendMode = androidx.compose.ui.graphics.BlendMode.Plus)
                drawPath(bolt, color = secondary.copy(alpha = 0.95f))
            }
        }
    }
}

private fun DrawScope.drawSun(
    center: Offset,
    radius: Float,
    phase: Float,
    sun: Color,
    ray: Color,
    glow: Color,
    rays: Int = 10
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = 0.45f), glow.copy(alpha = 0.12f), Color.Transparent),
            center = center,
            radius = radius * 2.6f
        ),
        radius = radius * 2.6f,
        center = center
    )
    rotate(degrees = phase * 360f, pivot = center) {
        repeat(rays) { index ->
            val angle = (index * (360f / rays)) * PI / 180.0
            val inner = radius * 1.42f
            val outer = radius * (1.7f + 0.1f * sin(phase * 2 * PI + index).toFloat())
            drawLine(
                color = ray.copy(alpha = 0.55f),
                start = Offset(
                    center.x + cos(angle).toFloat() * inner,
                    center.y + sin(angle).toFloat() * inner
                ),
                end = Offset(
                    center.x + cos(angle).toFloat() * outer,
                    center.y + sin(angle).toFloat() * outer
                ),
                strokeWidth = 2.4f * size.minDimension / 100f,
                cap = StrokeCap.Round
            )
        }
    }
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFF1C9), sun),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius * (1f + 0.02f * sin(phase * 2 * PI).toFloat()),
        center = center
    )
}

private fun DrawScope.drawNight(
    center: Offset,
    unit: Float,
    phase: Float,
    moon: Color,
    glow: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = 0.3f), Color.Transparent),
            center = center,
            radius = 36f * unit
        ),
        radius = 36f * unit,
        center = center
    )
    drawCircle(color = moon.copy(alpha = 0.16f), radius = 24f * unit, center = center)
    rotate(degrees = -28f, pivot = center) {
        drawArc(
            color = moon,
            startAngle = 40f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(center.x - 17f * unit, center.y - 17f * unit),
            size = Size(34f * unit, 34f * unit),
            style = Stroke(width = 9f * unit, cap = StrokeCap.Round)
        )
    }
    drawStars(
        size = Size(size.width, size.height),
        unit = unit,
        phase = phase,
        color = moon
    )
}

private fun DrawScope.drawStars(size: Size, unit: Float, phase: Float, color: Color) {
    val stars = listOf(
        0.2f to 0.24f, 0.34f to 0.14f, 0.72f to 0.2f, 0.83f to 0.36f,
        0.16f to 0.52f, 0.28f to 0.72f, 0.78f to 0.7f, 0.62f to 0.12f
    )
    stars.forEachIndexed { index, (x, y) ->
        val twinkle = (0.45f + 0.55f * ((sin(phase * 2 * PI + index * 1.4f).toFloat() + 1f) / 2f))
        drawCircle(
            color = color.copy(alpha = 0.5f * twinkle),
            radius = (0.9f + index % 2 * 0.5f) * unit,
            center = Offset(size.width * x, size.height * y)
        )
    }
}

private fun DrawScope.drawCloud(
    center: Offset,
    unit: Float,
    scale: Float,
    color: Color,
    shade: Color
) {
    val u = unit * scale
    val cx = center.x
    val cy = center.y

    drawRoundRect(
        color = shade,
        topLeft = Offset(cx - 27f * u, cy + 2f * u),
        size = Size(56f * u, 22f * u),
        cornerRadius = CornerRadius(12f * u)
    )
    drawCircle(color = color, radius = 10.5f * u, center = Offset(cx - 16f * u, cy - 1f * u))
    drawCircle(color = color, radius = 15.5f * u, center = Offset(cx + 1f * u, cy - 8f * u))
    drawCircle(color = color, radius = 11f * u, center = Offset(cx + 18f * u, cy))
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - 27f * u, cy - 1f * u),
        size = Size(56f * u, 23f * u),
        cornerRadius = CornerRadius(12f * u)
    )
}

private fun DrawScope.drawSnowflake(
    center: Offset,
    radius: Float,
    color: Color,
    rotation: Float,
    stroke: Float
) {
    rotate(degrees = rotation, pivot = center) {
        repeat(3) { index ->
            val angle = index * PI / 3.0
            drawLine(
                color = color,
                start = Offset(
                    center.x - cos(angle).toFloat() * radius,
                    center.y - sin(angle).toFloat() * radius
                ),
                end = Offset(
                    center.x + cos(angle).toFloat() * radius,
                    center.y + sin(angle).toFloat() * radius
                ),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}
