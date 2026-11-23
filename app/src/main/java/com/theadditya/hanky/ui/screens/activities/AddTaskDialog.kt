package com.theadditya.hanky.ui.screens.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.ui.theme.*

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
    var requiresOffline by remember { mutableStateOf(true) } // Default to Strict Offline for accountability
    var penaltyMinutes by remember { mutableStateOf(30) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Work", "Study", "Coding", "Reading", "Fitness", "Creative", "Personal")
    val durationPresets = listOf(15, 25, 45, 60, 90, 120)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AddCircle, contentDescription = null, tint = AccentOrange)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Daily Task",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 19.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Once committed, this task cannot be canceled or deleted today.",
                    color = AccentOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Task Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Name (e.g. Deep Work, LeetCode, Math Study)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Category Selection
                Text(
                    text = "Category",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentOrange,
                                selectedLabelColor = Color.White,
                                containerColor = CardBackground,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Target Duration & Presets
                Text(
                    text = "Target Duration",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    durationPresets.forEach { preset ->
                        val isSelected = durationMinutesText == preset.toString()
                        FilterChip(
                            selected = isSelected,
                            onClick = { durationMinutesText = preset.toString() },
                            label = { Text("${preset}m", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentOrange.copy(alpha = 0.25f),
                                selectedLabelColor = AccentOrange,
                                containerColor = CardBackground,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = durationMinutesText,
                    onValueChange = { durationMinutesText = it },
                    label = { Text("Duration (Minutes)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Data / Offline Rule Selection
                Text(
                    text = "Data & Connectivity Policy",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Strict Offline Card
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (requiresOffline) AccentOrange.copy(alpha = 0.15f) else CardBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { requiresOffline = true }
                            .then(
                                if (requiresOffline) Modifier.border(1.5.dp, AccentOrange, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.WifiOff,
                                    contentDescription = null,
                                    tint = if (requiresOffline) AccentOrange else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Strict Offline",
                                    fontWeight = FontWeight.Bold,
                                    color = if (requiresOffline) AccentOrange else TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Hard gate: data must be OFF to start.",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    // Online Allowed Card
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (!requiresOffline) AccentBlue.copy(alpha = 0.15f) else CardBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { requiresOffline = false }
                            .then(
                                if (!requiresOffline) Modifier.border(1.5.dp, AccentBlue, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = if (!requiresOffline) AccentBlue else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Online Allowed",
                                    fontWeight = FontWeight.Bold,
                                    color = if (!requiresOffline) AccentBlue else TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Flexible: internet permitted for research.",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Distraction Punishment Intensity
                Text(
                    text = "Distraction Punishment Intensity",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tiers = listOf(
                        Triple(15, "Light", AccentBlue),
                        Triple(30, "Standard", AccentOrange),
                        Triple(45, "Nuclear", AccentRed)
                    )
                    tiers.forEach { (mins, name, tint) ->
                        val isSelected = penaltyMinutes == mins
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) tint.copy(alpha = 0.18f) else CardBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { penaltyMinutes = mins }
                                .then(
                                    if (isSelected) Modifier.border(1.5.dp, tint, RoundedCornerShape(12.dp))
                                    else Modifier.border(1.dp, CardBackground, RoundedCornerShape(12.dp))
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) tint else TextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "+${mins}m",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) tint else TextSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (penaltyMinutes) {
                        15 -> "Gentle focus: infractions add +15 min to this task session."
                        45 -> "Hardcore lockdown: opening distraction apps adds +45 min!"
                        else -> "Ruthless discipline: infractions add +30 min to this task session."
                    },
                    color = when (penaltyMinutes) {
                        15 -> AccentBlue
                        45 -> AccentRed
                        else -> AccentOrange
                    },
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorMessage!!, color = AccentRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minutes = durationMinutesText.toIntOrNull()
                    if (title.isBlank()) {
                        errorMessage = "Please enter a task name"
                    } else if (minutes == null || minutes <= 0) {
                        errorMessage = "Please enter valid minutes (e.g. 25, 60)"
                    } else {
                        onConfirm(title, minutes, requiresOffline, selectedCategory, penaltyMinutes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
            ) {
                Text("Commit Task", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
