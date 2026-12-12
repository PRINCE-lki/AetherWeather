package com.aether.weather.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.HourlyForecast
import com.aether.weather.domain.model.formatTemperature
import com.aether.weather.domain.model.uvCategory
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalUnits
import com.aether.weather.util.clockTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TemperatureChart(
    hours: List<HourlyForecast>,
    modifier: Modifier = Modifier
) {
    if (hours.size < 2) return
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val points = remember(hours) { hours.map { it.temperatureC } }
    val min = points.min()
    val max = points.max()
    val range = (max - min).coerceAtLeast(1.0)
    var selected by remember(hours) { mutableIntStateOf(-1) }
    val reveal = remember(hours) { Animatable(0f) }

    LaunchedEffect(hours) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, animationSpec = tween(1_100))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .pointerInput(hours) {
                        detectTapGestures { offset ->
                            selected = chartIndex(offset.x, size.width.toFloat(), points.size)
                        }
                    }
                    .pointerInput(hours) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                selected = chartIndex(offset.x, size.width.toFloat(), points.size)
                            }
                        ) { change, _ ->
                            selected = chartIndex(change.position.x, size.width.toFloat(), points.size)
                        }
                    }
            ) {
                val left = 6f * density
                val right = size.width - 6f * density
                val top = 30f * density
                val bottom = size.height - 12f * density
                val width = right - left
                val height = bottom - top

                fun pointAt(index: Int): Offset {
                    val x = left + width * index / (points.size - 1).toFloat()
                    val normalized = ((points[index] - min) / range).toFloat()
                    val y = bottom - height * (0.08f + normalized * 0.84f)
                    return Offset(x, y)
                }

                val coords = points.indices.map(::pointAt)

                // Horizontal guides.
                repeat(3) { index ->
                    val y = top + height * (index / 2f)
                    drawLine(
                        color = palette.onBackground.copy(alpha = 0.07f),
                        start = Offset(left, y),
                        end = Offset(right, y),
                        strokeWidth = 1f * density
                    )
                }

                val line = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val previous = coords[i - 1]
                        val current = coords[i]
                        val midX = (previous.x + current.x) / 2f
                        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
                    }
                }
                val fill = Path().apply {
                    addPath(line)
                    lineTo(coords.last().x, bottom)
                    lineTo(coords.first().x, bottom)
                    close()
                }

                clipRect(right = left + width * reveal.value) {
                    drawPath(
                        path = fill,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.32f),
                                palette.accent.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            startY = top,
                            endY = bottom
                        )
                    )
                    drawPath(
                        path = line,
                        color = palette.accent,
                        style = Stroke(width = 3f * density, cap = StrokeCap.Round)
                    )
                    coords.forEachIndexed { index, point ->
                        if (index % 3 == 0 || index == coords.lastIndex) {
                            drawCircle(
                                color = palette.accent,
                                radius = 2.6f * density,
                                center = point
                            )
                            drawCircle(
                                color = palette.gradientBottom.copy(alpha = 0.9f),
                                radius = 1.1f * density,
                                center = point
                            )
                        }
                    }
                }

                if (selected in coords.indices) {
                    val point = coords[selected]
                    drawLine(
                        color = palette.onBackground.copy(alpha = 0.22f),
                        start = Offset(point.x, top - 6f * density),
                        end = Offset(point.x, bottom),
                        strokeWidth = 1f * density
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.35f), Color.Transparent),
                            center = point,
                            radius = 16f * density
                        ),
                        radius = 16f * density,
                        center = point
                    )
                    drawCircle(
                        color = palette.accent,
                        radius = 5f * density,
                        center = point
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2f * density,
                        center = point
                    )
                }
            }

            if (selected in hours.indices) {
                GlassPill(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 2.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 11.dp,
                        vertical = 6.dp
                    )
                ) {
                    Text(
                        text = "${hours[selected].time.clockTime()}  ·  " +
                            hours[selected].temperatureC.formatTemperature(units.temp),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(hours.first(), hours[hours.size / 2], hours.last()).forEach { hour ->
                Text(
                    text = hour.time.clockTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
            }
        }
    }
}

@Composable
fun HumidityChart(
    hours: List<HourlyForecast>,
    modifier: Modifier = Modifier
) {
    if (hours.size < 2) return
    val palette = LocalAetherPalette.current
    val values = remember(hours) { hours.map { it.humidity.coerceIn(0, 100) } }
    val min = values.min().coerceAtMost(35)
    val max = values.max().coerceAtLeast(95)
    val range = (max - min).coerceAtLeast(10)
    var selected by remember(hours) { mutableIntStateOf(-1) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .pointerInput(hours) {
                        detectTapGestures { offset ->
                            selected = chartIndex(offset.x, size.width.toFloat(), values.size)
                        }
                    }
                    .pointerInput(hours) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                selected = chartIndex(offset.x, size.width.toFloat(), values.size)
                            }
                        ) { change, _ ->
                            selected = chartIndex(change.position.x, size.width.toFloat(), values.size)
                        }
                    }
            ) {
                val left = 6f * density
                val right = size.width - 6f * density
                val top = 12f * density
                val bottom = size.height - 8f * density
                val width = right - left
                val height = bottom - top

                fun pointAt(index: Int): Offset {
                    val x = left + width * index / (values.size - 1).toFloat()
                    val y = bottom - height * ((values[index] - min) / range.toFloat())
                    return Offset(x, y)
                }

                val coords = values.indices.map(::pointAt)
                val line = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val previous = coords[i - 1]
                        val current = coords[i]
                        val midX = (previous.x + current.x) / 2f
                        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
                    }
                }
                val fill = Path().apply {
                    addPath(line)
                    lineTo(coords.last().x, bottom)
                    lineTo(coords.first().x, bottom)
                    close()
                }
                drawPath(
                    path = fill,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.accentSecondary.copy(alpha = 0.3f),
                            Color.Transparent
                        ),
                        startY = top,
                        endY = bottom
                    )
                )
                drawPath(
                    path = line,
                    color = palette.accentSecondary,
                    style = Stroke(width = 2.6f * density, cap = StrokeCap.Round)
                )
                if (selected in coords.indices) {
                    val point = coords[selected]
                    drawLine(
                        color = palette.onBackground.copy(alpha = 0.2f),
                        start = Offset(point.x, top),
                        end = Offset(point.x, bottom),
                        strokeWidth = 1f * density
                    )
                    drawCircle(color = palette.accentSecondary, radius = 4.5f * density, center = point)
                    drawCircle(color = Color.White, radius = 1.8f * density, center = point)
                }
            }

            if (selected in hours.indices) {
                GlassPill(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 0.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 11.dp,
                        vertical = 6.dp
                    )
                ) {
                    Text(
                        text = "${hours[selected].time.clockTime()}  ·  ${hours[selected].humidity}% humidity",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun PrecipitationBars(
    hours: List<HourlyForecast>,
    modifier: Modifier = Modifier
) {
    if (hours.isEmpty()) return
    val palette = LocalAetherPalette.current
    val items = remember(hours) { hours.take(12) }
    val reveal = remember(items) { Animatable(0f) }
    LaunchedEffect(items) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(900))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            val gap = 5f * density
            val count = items.size
            val barWidth = (size.width - gap * (count - 1).coerceAtLeast(1)) / count
            val bottom = size.height - 4f * density
            items.forEachIndexed { index, hour ->
                val x = index * (barWidth + gap)
                val probability = hour.precipitationProbability
                val fraction = if (probability <= 0) 0f else {
                    (probability / 100f).coerceIn(0.06f, 1f)
                } * reveal.value
                val height = (size.height - 18f * density) * fraction
                if (height <= 0f) return@forEachIndexed
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.accent,
                            palette.accent.copy(alpha = 0.32f)
                        ),
                        startY = bottom - height,
                        endY = bottom
                    ),
                    topLeft = Offset(x, bottom - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(barWidth / 2f)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0, items.size / 2, items.lastIndex).distinct().forEach { index ->
                Text(
                    text = if (index == 0) "Now" else items[index].time.clockTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
            }
        }
    }
}

@Composable
fun WindCompass(
    direction: Int,
    compassPoint: String,
    speedText: String,
    gustText: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    val needle = remember { Animatable(direction.toFloat()) }
    LaunchedEffect(direction) {
        val current = needle.value
        val target = current + ((((direction - current) % 360f) + 540f) % 360f) - 180f
        needle.animateTo(target, tween(1_000))
    }

    Box(modifier = modifier.size(176.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 8f * density
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.1f), Color.Transparent),
                    center = center,
                    radius = radius * 1.4f
                ),
                radius = radius * 1.4f,
                center = center
            )
            drawCircle(
                color = palette.onBackground.copy(alpha = 0.1f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.2f * density)
            )
            drawCircle(
                color = palette.onBackground.copy(alpha = 0.06f),
                radius = radius * 0.74f,
                center = center,
                style = Stroke(width = 1f * density)
            )
            repeat(24) { index ->
                if (index % 2 == 0) {
                    val angle = index * 15.0 * PI / 180.0
                    val start = Offset(
                        center.x + cos(angle).toFloat() * radius,
                        center.y + sin(angle).toFloat() * radius
                    )
                    val end = Offset(
                        center.x + cos(angle).toFloat() * (radius - if (index % 6 == 0) 12f * density else 6f * density),
                        center.y + sin(angle).toFloat() * (radius - if (index % 6 == 0) 12f * density else 6f * density)
                    )
                    drawLine(
                        color = palette.onBackground.copy(alpha = if (index % 6 == 0) 0.3f else 0.13f),
                        start = start,
                        end = end,
                        strokeWidth = if (index % 6 == 0) 1.8f * density else 1f * density,
                        cap = StrokeCap.Round
                    )
                }
            }

            rotate(degrees = needle.value, pivot = center) {
                val needleLength = radius * 0.62f
                val path = Path().apply {
                    moveTo(center.x, center.y - needleLength)
                    lineTo(center.x - 7f * density, center.y + needleLength * 0.18f)
                    lineTo(center.x, center.y + 2f * density)
                    lineTo(center.x + 7f * density, center.y + needleLength * 0.18f)
                    close()
                }
                drawPath(path, color = palette.accent)
                drawLine(
                    color = palette.warm.copy(alpha = 0.8f),
                    start = center,
                    end = Offset(center.x, center.y - needleLength * 0.8f),
                    strokeWidth = 2.2f * density,
                    cap = StrokeCap.Round
                )
                drawCircle(color = palette.onBackground, radius = 4.5f * density, center = center)
                drawCircle(color = palette.accent, radius = 2.4f * density, center = center)
            }
        }
        Text(
            text = "N",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
        )
        Text(
            text = "S",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
        )
        Text(
            text = "E",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
        )
        Text(
            text = "W",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = speedText,
                style = MaterialTheme.typography.titleLarge,
                color = palette.onBackground
            )
            Text(
                text = "$compassPoint · gusts $gustText",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted
            )
        }
    }
}

@Composable
fun UvGauge(
    uv: Double,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    val progress = animateFloatAsState(
        targetValue = (uv / 12.0).coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(1_000),
        label = "uvProgress"
    )
    Box(modifier = modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.TopCenter) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 11f * density
            val inset = stroke
            val arcSize = Size(size.width - inset * 2, (size.height - 18f * density) * 2f)
            val topLeft = Offset(inset, 16f * density)
            drawArc(
                color = palette.onBackground.copy(alpha = 0.08f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF66C9A8),
                        Color(0xFFF1D06A),
                        Color(0xFFF29B5B),
                        Color(0xFFE0607E),
                        Color(0xFF9A62E8)
                    ),
                    center = Offset(size.width / 2f, topLeft.y + arcSize.height / 2f)
                ),
                startAngle = 180f,
                sweepAngle = 180f * progress.value,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val angle = (180f + 180f * progress.value) * PI / 180.0
            val center = Offset(size.width / 2f, topLeft.y + arcSize.height / 2f)
            val radiusX = arcSize.width / 2f
            val radiusY = arcSize.height / 2f
            val dot = Offset(
                center.x + cos(angle).toFloat() * radiusX,
                center.y + sin(angle).toFloat() * radiusY
            )
            drawCircle(
                color = palette.warm.copy(alpha = 0.35f),
                radius = 10f * density,
                center = dot
            )
            drawCircle(color = Color.White, radius = 5f * density, center = dot)
        }
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "UV ${uv.roundToInt()}",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.onBackground
            )
            Text(
                text = uvCategory(uv).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.warm,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PressureSparkline(
    hours: List<HourlyForecast>,
    modifier: Modifier = Modifier
) {
    if (hours.size < 2) return
    val palette = LocalAetherPalette.current
    val values = remember(hours) { hours.take(24).map { it.pressureHpa } }
    val min = values.min() - 1.5
    val max = values.max() + 1.5
    val range = (max - min).coerceAtLeast(1.0)
    val reveal = remember(values) { Animatable(0f) }
    LaunchedEffect(values) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(950))
    }

    Canvas(modifier = modifier.fillMaxWidth().height(76.dp)) {
        val left = 4f * density
        val right = size.width - 4f * density
        val top = 8f * density
        val bottom = size.height - 8f * density
        val width = right - left
        fun pointAt(index: Int): Offset {
            val x = left + width * index / (values.size - 1).toFloat()
            val y = bottom - (bottom - top) * ((values[index] - min) / range).toFloat()
            return Offset(x, y)
        }
        val coords = values.indices.map(::pointAt)
        val line = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val previous = coords[i - 1]
                val current = coords[i]
                val midX = (previous.x + current.x) / 2f
                cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
            }
        }
        clipRect(right = left + width * reveal.value) {
            drawPath(
                path = line,
                color = palette.warm,
                style = Stroke(width = 2.4f * density, cap = StrokeCap.Round)
            )
            coords.forEachIndexed { index, point ->
                if (index % 4 == 0 || index == coords.lastIndex) {
                    drawCircle(color = palette.warm, radius = 2f * density, center = point)
                }
            }
        }
    }
}

@Composable
fun MetricLabelRow(
    first: String,
    mid: String,
    last: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(first, style = MaterialTheme.typography.labelSmall, color = palette.onBackgroundMuted)
        Text(mid, style = MaterialTheme.typography.labelSmall, color = palette.onBackgroundMuted)
        Text(last, style = MaterialTheme.typography.labelSmall, color = palette.onBackgroundMuted)
    }
}

private fun chartIndex(x: Float, width: Float, count: Int): Int {
    val left = width * 0.04f
    val right = width * 0.96f
    val fraction = ((x - left) / (right - left)).coerceIn(0f, 1f)
    return (fraction * (count - 1)).roundToInt().coerceIn(0, count - 1)
}
