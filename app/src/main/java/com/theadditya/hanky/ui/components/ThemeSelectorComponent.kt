package com.theadditya.hanky.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.launch

private data class ThemeModeOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Neo-Brutalist Theme Mode & Color Palette Selector Component.
 * Supports Light & Dark modes and 6 curated color themes.
 */
@Composable
fun ThemeAndPaletteSelectorCard(
    modifier: Modifier = Modifier
) {
    val prefs = HankyApplication.instance.preferencesManager
    val scope = rememberCoroutineScope()

    val currentThemeMode by prefs.themeMode.collectAsState(initial = "LIGHT")
    val currentColorTheme by prefs.colorTheme.collectAsState(initial = "HANKY_ORCHID")
    val currentFontScale by prefs.fontScale.collectAsState(initial = "DEFAULT")

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, NeoBorder),
        modifier = modifier
            .fillMaxWidth()
            .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = AccentOrange)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Appearance",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Theme Mode Segmented Control (Light / Dark / System)
            Text(
                text = "THEME",
                color = AccentOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NeoInset)
                    .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val modes = listOf(
                    ThemeModeOption("LIGHT", "Light", Icons.Default.LightMode),
                    ThemeModeOption("DARK", "Dark", Icons.Default.DarkMode),
                    ThemeModeOption("SYSTEM", "System", Icons.Default.SettingsSuggest)
                )
                modes.forEach { mode ->
                    val isSelected = currentThemeMode.equals(mode.key, ignoreCase = true)
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) AccentOrange else Color.Transparent,
                        animationSpec = tween(durationMillis = 220),
                        label = "themeModePillBg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillBg)
                            .clickable {
                                scope.launch { prefs.setThemeMode(mode.key) }
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Font Size Customization Segmented Control (Small / Default / Large)
            Text(
                text = "FONT SIZE",
                color = AccentOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NeoInset)
                    .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val fontSizes = listOf(
                    "SMALL" to "A- Small",
                    "DEFAULT" to "A Default",
                    "LARGE" to "A+ Large"
                )
                fontSizes.forEach { (scaleKey, scaleLabel) ->
                    val isSelected = currentFontScale.equals(scaleKey, ignoreCase = true)
                    val fontPillBg by animateColorAsState(
                        targetValue = if (isSelected) AccentOrange else Color.Transparent,
                        animationSpec = tween(durationMillis = 220),
                        label = "fontSizePillBg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(fontPillBg)
                            .clickable {
                                scope.launch { prefs.setFontScale(scaleKey) }
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = scaleLabel,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Color Palette Selector (2 in one row for compact space-saving layout)
            Text(
                text = "ACCENT COLOR",
                color = AccentOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            val palettePairs = remember { ColorThemePalette.entries.chunked(2) }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                palettePairs.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { palette ->
                            val isSelected = currentColorTheme.equals(palette.id, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) AccentOrange.copy(alpha = 0.12f) else NeoInset)
                                    .border(
                                        BorderStroke(
                                            if (isSelected) 2.dp else 1.dp,
                                            if (isSelected) AccentOrange else NeoBorder
                                        ),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        scope.launch { prefs.setColorTheme(palette.id) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            palette.previewColors.forEach { col ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(col)
                                                        .border(BorderStroke(1.dp, Color.Black.copy(alpha = 0.25f)), CircleShape)
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "Active",
                                                tint = AccentOrange,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = palette.displayName,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = palette.description,
                                            color = TextSecondary,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
