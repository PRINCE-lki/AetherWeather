package com.aether.weather.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.AppSettings

val AetherShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun AetherTheme(
    darkTheme: Boolean,
    weatherCode: Int,
    isDay: Boolean,
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val palette = remember(darkTheme, weatherCode, isDay) {
        paletteFor(weatherCode, isDay, darkTheme)
    }
    val units = remember(settings.tempUnit, settings.windUnit) {
        Units(settings.tempUnit, settings.windUnit)
    }

    CompositionLocalProvider(
        LocalAetherPalette provides palette,
        LocalUnits provides units,
        LocalReduceMotion provides settings.reduceMotion
    ) {
        MaterialTheme(
            colorScheme = palette.scheme(),
            typography = AetherTypography,
            shapes = AetherShapes,
            content = content
        )
    }
}

/** Reusable rounded glass shapes. */
object AetherShape {
    val card = RoundedCornerShape(26.dp)
    val tile = RoundedCornerShape(22.dp)
    val pill = CircleShape
    val bar = RoundedCornerShape(30.dp)
}
