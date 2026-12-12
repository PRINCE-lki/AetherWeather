package com.aether.weather.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.WeatherSnapshot
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.util.clockTime
import com.aether.weather.util.sunProgress
import java.time.Duration

@Composable
fun SunPathCard(
    snapshot: WeatherSnapshot,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    val day = snapshot.today
    val sunrise = day?.sunrise
    val sunset = day?.sunset
    val progressState = animateFloatAsState(
        targetValue = snapshot.sunProgress(),
        animationSpec = tween(1_200),
        label = "sunProgress"
    )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = palette.warm,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Sunrise & sunset",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground
                )
            }
            Text(
                text = daylightLabel(sunrise, sunset),
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
        ) {
            val left = 18f * density
            val right = size.width - 18f * density
            val baseY = size.height - 16f * density
            val peakY = 12f * density
            val centerX = (left + right) / 2f

            val arc = Path().apply {
                moveTo(left, baseY)
                quadraticTo(centerX, peakY, right, baseY)
            }

            drawLine(
                color = palette.onBackground.copy(alpha = 0.12f),
                start = Offset(left, baseY),
                end = Offset(right, baseY),
                strokeWidth = 1f * density,
                cap = StrokeCap.Round
            )
            drawPath(
                path = arc,
                color = palette.onBackground.copy(alpha = 0.14f),
                style = Stroke(
                    width = 1.8f * density,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * density, 7f * density))
                )
            )

            val t = progressState.value.coerceIn(0f, 1f)
            val inv = 1f - t
            val sunX = inv * inv * left + 2f * inv * t * centerX + t * t * right
            val sunY = inv * inv * baseY + 2f * inv * t * peakY + t * t * baseY

            val sunRadius = 7f * density
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.warm.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(sunX, sunY),
                    radius = sunRadius * 3.2f
                ),
                radius = sunRadius * 3.2f,
                center = Offset(sunX, sunY)
            )
            drawCircle(color = palette.warm, radius = sunRadius, center = Offset(sunX, sunY))
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = sunRadius * 0.35f,
                center = Offset(sunX - sunRadius * 0.25f, sunY - sunRadius * 0.25f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "SUNRISE",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = sunrise?.clockTime() ?: "--:--",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "SUNSET",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = sunset?.clockTime() ?: "--:--",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun daylightLabel(rise: java.time.LocalDateTime?, set: java.time.LocalDateTime?): String {
    if (rise == null || set == null) return ""
    val duration = Duration.between(rise, set)
    val hours = duration.toHours()
    val minutes = duration.toMinutes() % 60
    return "${hours}h ${minutes.toString().padStart(2, '0')}m daylight"
}
