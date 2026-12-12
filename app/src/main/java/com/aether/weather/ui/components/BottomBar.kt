package com.aether.weather.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aether.weather.ui.theme.AetherShape
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.Manrope

data class AetherNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val aetherNavItems = listOf(
    AetherNavItem("home", "Today", Icons.Rounded.Home),
    AetherNavItem("forecast", "Forecast", Icons.Rounded.CalendarMonth),
    AetherNavItem("explore", "Explore", Icons.Rounded.Search),
    AetherNavItem("details", "Details", Icons.Rounded.BarChart),
    AetherNavItem("settings", "Settings", Icons.Rounded.Settings)
)

@Composable
fun AetherBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = AetherShape.bar,
                    ambientColor = palette.shadow,
                    spotColor = palette.shadow
                )
                .clip(AetherShape.bar)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.glassHighlight,
                            palette.glassStrong.copy(alpha = 0.9f),
                            palette.glassStrong
                        )
                    )
                )
                .border(1.dp, palette.glassBorder.copy(alpha = 0.8f), AetherShape.bar)
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            aetherNavItems.forEach { item ->
                BottomBarItem(
                    item = item,
                    selected = currentRoute == item.route,
                    onClick = { onSelect(item.route) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    item: AetherNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    val tint by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.onBackgroundMuted,
        label = "navTint"
    )
    val background by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.12f) else Color.Transparent,
        label = "navBackground"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.94f,
        animationSpec = spring(stiffness = 500f),
        label = "navScale"
    )

    Box(
        modifier = modifier
            .padding(horizontal = 1.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(background)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = item.label,
                fontFamily = Manrope,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                color = tint,
                maxLines = 1
            )
        }
    }
}
