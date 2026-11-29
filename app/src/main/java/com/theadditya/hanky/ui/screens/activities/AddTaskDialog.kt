package com.theadditya.hanky.ui.screens.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.ui.components.HankyModalBottomSheet
import com.theadditya.hanky.ui.components.HankyPillChip
import com.theadditya.hanky.ui.components.HankySheetHeader
import com.theadditya.hanky.ui.components.hankyInteractive
import com.theadditya.hanky.ui.components.hankyTextFieldColors
import com.theadditya.hanky.ui.components.resolve3DShadowColor
import com.theadditya.hanky.ui.theme.*

/**
 * Spacious, thumb-friendly ModalBottomSheet for adding a daily committed task.
 * Preserves the AddTaskDialog function signature for seamless integration.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        durationMinutes: Int,
        requiresOffline: Boolean,
        category: String,
        penaltyMinutesPerInfraction: Int
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var durationMinutesText by remember { mutableStateOf("60") }
    var selectedCategory by remember { mutableStateOf("Work") }
    var requiresOffline by remember { mutableStateOf(true) }
    var penaltyMinutes by remember { mutableIntStateOf(30) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val categories = remember { listOf("Work", "Study", "Coding", "Reading", "Fitness", "Creative", "Personal") }
    val durationPresets = remember { listOf(15, 25, 45, 60, 90, 120) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    HankyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            HankySheetHeader(
                title = "New Task",
                subtitle = "Committed tasks stay locked for today",
                onDismiss = onDismiss
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Task Title
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text("Task name") },
                    placeholder = { Text("e.g. Deep Work, LeetCode, Math Study", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                // Duration Presets + Custom Input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Duration",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        durationPresets.forEach { preset ->
                            HankyPillChip(
                                label = "${preset}m",
                                selected = durationMinutesText == preset.toString(),
                                onClick = {
                                    durationMinutesText = preset.toString()
                                    errorMessage = null
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = durationMinutesText,
                        onValueChange = {
                            durationMinutesText = it.filter { ch -> ch.isDigit() }
                            errorMessage = null
                        },
                        label = { Text("Custom minutes") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = hankyTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Category Chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Category",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            HankyPillChip(
                                label = cat,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat }
                            )
                        }
                    }
                }

                // Network Policy
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Connectivity",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NetworkModeOptionCard(
                            title = "Strict Offline",
                            subtitle = "Requires internet off",
                            icon = Icons.Default.WifiOff,
                            selected = requiresOffline,
                            accent = AccentOrange,
                            onClick = { requiresOffline = true },
                            modifier = Modifier.weight(1f)
                        )
                        NetworkModeOptionCard(
                            title = "Online Allowed",
                            subtitle = "Internet permitted",
                            icon = Icons.Default.Wifi,
                            selected = !requiresOffline,
                            accent = AccentBlue,
                            onClick = { requiresOffline = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Distraction Penalty
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Distraction Penalty",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tiers = listOf(
                            Triple(15, "Light", AccentBlue),
                            Triple(30, "Standard", AccentOrange),
                            Triple(45, "Strict", AccentRed)
                        )
                        tiers.forEach { (mins, name, tint) ->
                            val isSelected = penaltyMinutes == mins
                            val tileShape = RoundedCornerShape(12.dp)
                            val tileShadow = if (isSelected) tint.copy(alpha = 0.35f) else resolve3DShadowColor(LocalHankyColors.current)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .shadow(
                                        elevation = if (isSelected) 4.dp else 2.dp,
                                        shape = tileShape,
                                        clip = false,
                                        ambientColor = tileShadow,
                                        spotColor = tileShadow
                                    )
                                    .hankyInteractive(cornerRadius = 12.dp, pressScale = 0.96f) {
                                        penaltyMinutes = mins
                                    }
                                    .background(if (isSelected) tint.copy(alpha = 0.14f) else SurfaceDark)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) tint.copy(alpha = 0.65f) else DividerColor.copy(alpha = 0.7f),
                                        shape = tileShape
                                    )
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = name,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) tint else TextPrimary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "+${mins}m",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) tint else TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = AccentRed,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Sticky Action
            Button(
                onClick = {
                    val minutes = durationMinutesText.toIntOrNull()
                    if (title.isBlank()) {
                        errorMessage = "Please enter a task name"
                    } else if (minutes == null || minutes <= 0) {
                        errorMessage = "Please enter valid minutes (e.g. 25, 60)"
                    } else {
                        onConfirm(title.trim(), minutes, requiresOffline, selectedCategory, penaltyMinutes)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentOrange,
                    contentColor = OnNeoPrimary
                )
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Commit Task for Today", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun NetworkModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(14.dp)
    val tileShadow = if (selected) accent.copy(alpha = 0.35f) else resolve3DShadowColor(LocalHankyColors.current)
    Column(
        modifier = modifier
            .shadow(
                elevation = if (selected) 4.dp else 2.dp,
                shape = tileShape,
                clip = false,
                ambientColor = tileShadow,
                spotColor = tileShadow
            )
            .hankyInteractive(cornerRadius = 14.dp, pressScale = 0.97f, onClick = onClick)
            .background(if (selected) accent.copy(alpha = 0.12f) else SurfaceDark)
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else DividerColor.copy(alpha = 0.7f),
                shape = tileShape
            )
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) HankyIconTint else HankyIconTint.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) accent else TextPrimary,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            color = TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        )
    }
}
