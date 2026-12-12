package com.aether.weather.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aether.weather.domain.model.Sky
import com.aether.weather.domain.model.TempUnit
import com.aether.weather.domain.model.WindUnit
import com.aether.weather.domain.model.conditionFor

@Immutable
data class AetherPalette(
    val gradientTop: Color,
    val gradientMid: Color,
    val gradientBottom: Color,
    val accent: Color,
    val accentSecondary: Color,
    val warm: Color,
    val onBackground: Color,
    val onBackgroundMuted: Color,
    val glass: Color,
    val glassStrong: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val shadow: Color,
    val isDark: Boolean
) {
    fun scheme(): ColorScheme {
        val surface = if (isDark) Color(0xFF0D1626) else Color(0xFFF8FBFF)
        val container = if (isDark) Color(0xFF162236) else Color(0xFFEDF4FD)
        return if (isDark) {
            darkColorScheme(
                primary = accent,
                onPrimary = Color(0xFF001B2E),
                primaryContainer = accent.copy(alpha = 0.18f),
                onPrimaryContainer = accent,
                secondary = accentSecondary,
                onSecondary = Color(0xFF1A0F2E),
                tertiary = warm,
                background = gradientBottom,
                onBackground = onBackground,
                surface = surface,
                onSurface = onBackground,
                surfaceVariant = container,
                onSurfaceVariant = onBackgroundMuted,
                outline = glassBorder,
                outlineVariant = glassBorder.copy(alpha = 0.5f),
                error = Color(0xFFFFB4AB),
                inverseSurface = Color(0xFFE7EEF9),
                inverseOnSurface = Color(0xFF101827)
            )
        } else {
            lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = accent.copy(alpha = 0.12f),
                onPrimaryContainer = accent,
                secondary = accentSecondary,
                onSecondary = Color.White,
                tertiary = warm,
                background = gradientBottom,
                onBackground = onBackground,
                surface = surface,
                onSurface = onBackground,
                surfaceVariant = container,
                onSurfaceVariant = onBackgroundMuted,
                outline = glassBorder.copy(alpha = 0.7f),
                outlineVariant = glassBorder.copy(alpha = 0.35f),
                error = Color(0xFFBA1A1A),
                inverseSurface = Color(0xFF16202E),
                inverseOnSurface = Color(0xFFF2F6FC)
            )
        }
    }
}

val LocalAetherPalette = staticCompositionLocalOf {
    paletteFor(weatherCode = 0, isDay = true, dark = true)
}

@Immutable
data class Units(
    val temp: TempUnit = TempUnit.CELSIUS,
    val wind: WindUnit = WindUnit.KMH
)

val LocalUnits = staticCompositionLocalOf { Units() }

val LocalReduceMotion = staticCompositionLocalOf { false }

fun paletteFor(weatherCode: Int, isDay: Boolean, dark: Boolean): AetherPalette {
    val sky = conditionFor(weatherCode).sky
    return if (dark) darkPalette(sky, isDay) else lightPalette(sky)
}

private fun darkPalette(sky: Sky, isDay: Boolean): AetherPalette {
    val base = when (sky) {
        Sky.CLEAR -> if (isDay) PaletteD(
            top = 0xFF061A38, mid = 0xFF0B3E6E, bottom = 0xFF1B6C9D,
            accent = 0xFF92D6FF, secondary = 0xFFFFD28C, warm = 0xFFFFC06B
        ) else PaletteD(
            top = 0xFF030616, mid = 0xFF0B1430, bottom = 0xFF1B2A55,
            accent = 0xFFB9C9FF, secondary = 0xFFFFD7A1, warm = 0xFFF6C57A
        )
        Sky.PARTLY_CLOUDY -> if (isDay) PaletteD(
            top = 0xFF08213D, mid = 0xFF124E79, bottom = 0xFF2A7192,
            accent = 0xFF9EDBFF, secondary = 0xFFFFD6A0, warm = 0xFFFFC36F
        ) else PaletteD(
            top = 0xFF050A1C, mid = 0xFF101C3A, bottom = 0xFF263A5E,
            accent = 0xFFB7CDF3, secondary = 0xFFF3D3A4, warm = 0xFFF2C47C
        )
        Sky.CLOUDY -> PaletteD(
            top = 0xFF0A131F, mid = 0xFF1A2B3C, bottom = 0xFF2C4558,
            accent = 0xFFC6DDF0, secondary = 0xFFA9C9E8, warm = 0xFFE7C79E
        )
        Sky.FOG -> PaletteD(
            top = 0xFF0F151C, mid = 0xFF222C35, bottom = 0xFF3B4854,
            accent = 0xFFD8E4EE, secondary = 0xFFB6C7D6, warm = 0xFFE4D3BE
        )
        Sky.RAIN -> PaletteD(
            top = 0xFF041318, mid = 0xFF0A2A31, bottom = 0xFF154851,
            accent = 0xFF82E8DD, secondary = 0xFF8FB9F5, warm = 0xFFFFD08F
        )
        Sky.SNOW -> PaletteD(
            top = 0xFF081422, mid = 0xFF17324C, bottom = 0xFF2A5371,
            accent = 0xFFCDEDFF, secondary = 0xFFA8D4F5, warm = 0xFFFFE1B8
        )
        Sky.THUNDER -> PaletteD(
            top = 0xFF0A0517, mid = 0xFF22123C, bottom = 0xFF3A1D5B,
            accent = 0xFFD3B4FF, secondary = 0xFFFFD27A, warm = 0xFFFFC75E
        )
    }
    return base.toPalette(isDark = true)
}

private fun lightPalette(sky: Sky): AetherPalette {
    val base = when (sky) {
        Sky.CLEAR -> PaletteD(
            top = 0xFFAFDBFF, mid = 0xFFDDEFFF, bottom = 0xFFFFF2E0,
            accent = 0xFF0A63C3, secondary = 0xFFD97C25, warm = 0xFFE8963C
        )
        Sky.PARTLY_CLOUDY -> PaletteD(
            top = 0xFFB9D9F2, mid = 0xFFE1EEF8, bottom = 0xFFFDF3E7,
            accent = 0xFF1267A9, secondary = 0xFFC5772A, warm = 0xFFE39946
        )
        Sky.CLOUDY -> PaletteD(
            top = 0xFFC9D9E7, mid = 0xFFE3EDF5, bottom = 0xFFF5F8FA,
            accent = 0xFF2B6288, secondary = 0xFF607A91, warm = 0xFFB78049
        )
        Sky.FOG -> PaletteD(
            top = 0xFFD7DEE4, mid = 0xFFE9EEF1, bottom = 0xFFF7F8F9,
            accent = 0xFF4E6675, secondary = 0xFF788A98, warm = 0xFFA88765
        )
        Sky.RAIN -> PaletteD(
            top = 0xFFBED9E5, mid = 0xFFDDECF2, bottom = 0xFFF0F7F9,
            accent = 0xFF116A80, secondary = 0xFF3B7F9E, warm = 0xFFB87F45
        )
        Sky.SNOW -> PaletteD(
            top = 0xFFD9EBFA, mid = 0xFFF0F8FF, bottom = 0xFFFFFFFF,
            accent = 0xFF2D7CB5, secondary = 0xFF6499C2, warm = 0xFFC79A62
        )
        Sky.THUNDER -> PaletteD(
            top = 0xFFD6CBEC, mid = 0xFFE9E2F7, bottom = 0xFFF6F1FB,
            accent = 0xFF6842B5, secondary = 0xFF8B64C9, warm = 0xFFB4763D
        )
    }
    return base.toPalette(isDark = false)
}

private data class PaletteD(
    val top: Long,
    val mid: Long,
    val bottom: Long,
    val accent: Long,
    val secondary: Long,
    val warm: Long
)

private fun PaletteD.toPalette(isDark: Boolean): AetherPalette {
    val onBackground = if (isDark) Color(0xFFF3F8FF) else Color(0xFF0A1727)
    val muted = if (isDark) Color(0xFFF3F8FF).copy(alpha = 0.62f) else Color(0xFF24384C).copy(alpha = 0.64f)
    val glassBase = if (isDark) Color(0xFF0B1524) else Color.White
    return AetherPalette(
        gradientTop = Color(top),
        gradientMid = Color(mid),
        gradientBottom = Color(bottom),
        accent = Color(accent),
        accentSecondary = Color(secondary),
        warm = Color(warm),
        onBackground = onBackground,
        onBackgroundMuted = muted,
        glass = glassBase.copy(alpha = if (isDark) 0.34f else 0.52f),
        glassStrong = glassBase.copy(alpha = if (isDark) 0.62f else 0.78f),
        glassBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f),
        glassHighlight = if (isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.35f),
        shadow = if (isDark) Color.Black.copy(alpha = 0.35f) else Color(0xFF1B4266).copy(alpha = 0.14f),
        isDark = isDark
    )
}
