package com.aether.weather.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.aether.weather.domain.model.Sky
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
    val x: Float,
    val y: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float
)

/**
 * Full-screen atmosphere behind the app: an animated weather gradient, soft light blooms, stars,
 * rain, snow or drifting clouds. Drawing happens in the draw phase, so the animation stays smooth
 * without recomposing the screen.
 */
@Composable
fun WeatherBackdrop(
    sky: Sky,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val palette = LocalAetherPalette.current
    val reduceMotion = LocalReduceMotion.current
    val moving = animated && !reduceMotion

    val top = animateColorAsState(palette.gradientTop, tween(1_400), label = "skyTop")
    val mid = animateColorAsState(palette.gradientMid, tween(1_400), label = "skyMid")
    val bottom = animateColorAsState(palette.gradientBottom, tween(1_400), label = "skyBottom")

    val transition = rememberInfiniteTransition(label = "atmosphere")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(22_000, easing = LinearEasing)),
        label = "atmospherePhase"
    )
    val staticProgress = remember { androidx.compose.runtime.mutableFloatStateOf(0.18f) }

    val rain = remember {
        val random = Random(91)
        List(34) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat(),
                speed = 2.4f + random.nextFloat() * 1.8f,
                size = 0.35f + random.nextFloat() * 0.75f,
                alpha = 0.18f + random.nextFloat() * 0.36f
            )
        }
    }
    val snow = remember {
        val random = Random(37)
        List(28) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat(),
                speed = 0.35f + random.nextFloat() * 0.45f,
                size = 1.4f + random.nextFloat() * 2.8f,
                alpha = 0.28f + random.nextFloat() * 0.45f
            )
        }
    }
    val stars = remember {
        val random = Random(12)
        List(46) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat() * 0.62f,
                speed = 0.4f + random.nextFloat() * 0.8f,
                size = 0.7f + random.nextFloat() * 1.6f,
                alpha = 0.25f + random.nextFloat() * 0.6f
            )
        }
    }

    Canvas(modifier = modifier) {
        val phase = if (moving) progress.value else staticProgress.floatValue

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to top.value,
                    0.45f to mid.value,
                    1f to bottom.value
                )
            )
        )

        // Horizon light: warmth at sunset, cool during the day.
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.warm.copy(alpha = if (isDay) 0.16f else 0.05f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.82f, size.height * 0.02f),
                radius = size.width * 0.95f
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.accent.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                startY = size.height * 0.55f,
                endY = size.height
            )
        )

        when (sky) {
            Sky.CLEAR -> if (isDay) {
                drawSunBloom(size, phase, palette.warm)
            } else {
                drawNightSky(size, phase, stars, palette.accentSecondary)
            }
            Sky.PARTLY_CLOUDY -> {
                if (isDay) drawSunBloom(size, phase, palette.warm, strength = 0.7f)
                drawNightSky(size, phase, stars, palette.accentSecondary, strength = 0.35f)
                drawCloudField(size, phase, palette)
            }
            Sky.CLOUDY -> drawCloudField(size, phase, palette, density = 5)
            Sky.FOG -> {
                drawCloudField(size, phase, palette, density = 3)
                drawFogBands(size, phase, palette)
            }
            Sky.RAIN -> {
                drawCloudField(size, phase, palette, density = 3, strength = 0.5f)
                drawRain(size, phase, rain, palette.accent)
            }
            Sky.SNOW -> {
                drawCloudField(size, phase, palette, density = 2, strength = 0.35f)
                drawSnow(size, phase, snow)
            }
            Sky.THUNDER -> {
                drawCloudField(size, phase, palette, density = 4, strength = 0.6f)
                drawRain(size, phase, rain, palette.accentSecondary)
                val flash = ((sin(phase * 8 * PI) + 1f) / 2f).toFloat()
                if (flash > 0.94f) {
                    drawRect(color = palette.accentSecondary.copy(alpha = 0.05f))
                }
            }
        }

        // Very light vignette to keep content readable.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = if (palette.isDark) 0.02f else 0.01f),
                    Color.Transparent,
                    Color.Black.copy(alpha = if (palette.isDark) 0.16f else 0.03f)
                )
            )
        )
    }
}

private fun DrawScope.drawSunBloom(
    size: Size,
    phase: Float,
    color: Color,
    strength: Float = 1f
) {
    val pulse = 0.92f + 0.08f * sin(phase * 2 * PI).toFloat()
    val center = Offset(size.width * 0.84f, size.height * 0.08f)
    val radius = size.width * 0.46f * pulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = 0.20f * strength),
                color.copy(alpha = 0.08f * strength),
                Color.Transparent
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f * strength),
                color.copy(alpha = 0.18f * strength),
                Color.Transparent
            ),
            center = center,
            radius = size.width * 0.17f
        ),
        radius = size.width * 0.17f,
        center = center
    )
}

private fun DrawScope.drawNightSky(
    size: Size,
    phase: Float,
    stars: List<Particle>,
    starColor: Color,
    strength: Float = 1f
) {
    val moonCenter = Offset(size.width * 0.8f, size.height * 0.14f)
    val glow = size.width * 0.3f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                starColor.copy(alpha = 0.12f * strength),
                Color.Transparent
            ),
            center = moonCenter,
            radius = glow
        ),
        radius = glow,
        center = moonCenter
    )
    drawCircle(
        color = starColor.copy(alpha = 0.55f * strength),
        radius = size.width * 0.022f,
        center = moonCenter
    )
    stars.forEachIndexed { index, star ->
        val twinkle = (0.55f + 0.45f * ((sin(phase * 2 * PI * star.speed + index) + 1f) / 2f)).toFloat()
        drawCircle(
            color = Color.White.copy(alpha = star.alpha * twinkle * strength),
            radius = star.size * density * 0.9f,
            center = Offset(size.width * star.x, size.height * star.y)
        )
    }
}

private fun DrawScope.drawCloudField(
    size: Size,
    phase: Float,
    palette: com.aether.weather.ui.theme.AetherPalette,
    density: Int = 4,
    strength: Float = 1f
) {
    val cloudColor = if (palette.isDark) Color.White else Color.White
    repeat(density) { index ->
        val drift = sin(phase * 2 * PI + index * 1.3f).toFloat() * size.width * 0.045f
        val x = size.width * (0.12f + index * 0.24f) + drift
        val y = size.height * (0.14f + (index % 2) * 0.11f)
        val radius = size.width * (0.2f + (index % 3) * 0.06f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cloudColor.copy(alpha = 0.075f * strength),
                    cloudColor.copy(alpha = 0.025f * strength),
                    Color.Transparent
                ),
                center = Offset(x, y),
                radius = radius
            ),
            radius = radius,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawRain(
    size: Size,
    phase: Float,
    drops: List<Particle>,
    color: Color
) {
    drops.forEach { drop ->
        val progress = ((phase * drop.speed + drop.y) % 1f)
        val x = size.width * drop.x + progress * size.width * 0.015f
        val y = size.height * (progress * 1.25f - 0.12f)
        val length = (14f + drop.size * 16f) * density
        drawLine(
            color = color.copy(alpha = drop.alpha),
            start = Offset(x, y),
            end = Offset(x - 4f * density, y + length),
            strokeWidth = 1.2f * density,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnow(size: Size, phase: Float, flakes: List<Particle>) {
    flakes.forEachIndexed { index, flake ->
        val progress = ((phase * flake.speed + flake.y) % 1.1f) - 0.05f
        val sway = sin(phase * 2 * PI * 1.5f + index * 0.9f).toFloat() * size.width * 0.018f
        val x = size.width * flake.x + sway
        val y = size.height * progress
        drawCircle(
            color = Color.White.copy(alpha = flake.alpha),
            radius = flake.size * density,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawFogBands(
    size: Size,
    phase: Float,
    palette: com.aether.weather.ui.theme.AetherPalette
) {
    repeat(4) { index ->
        val y = size.height * (0.32f + index * 0.16f)
        val offset = sin(phase * 2 * PI + index * 1.2f).toFloat() * size.width * 0.03f
        drawLine(
            color = Color.White.copy(alpha = 0.035f),
            start = Offset(-size.width * 0.1f + offset, y),
            end = Offset(size.width * 1.1f + offset, y),
            strokeWidth = size.height * 0.09f,
            cap = StrokeCap.Round
        )
    }
}
