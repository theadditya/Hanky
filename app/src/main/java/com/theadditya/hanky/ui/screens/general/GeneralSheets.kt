package com.theadditya.hanky.ui.screens.general

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.data.model.DistractionAppEntity
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.HankyPillChip
import com.theadditya.hanky.ui.components.HankySettingRow
import com.theadditya.hanky.ui.components.HankySheetHeader
import com.theadditya.hanky.ui.components.hankyInteractive
import com.theadditya.hanky.ui.components.hankyTextFieldColors
import com.theadditya.hanky.ui.theme.*
import com.theadditya.hanky.util.ActiveHoursCalculator
import com.theadditya.hanky.util.PermissionUtils
import com.theadditya.hanky.util.ToneStorageHelper
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsBottomSheet(
    hasUsageAccess: Boolean,
    hasPhonePermission: Boolean,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HankySheetHeader(
                title = "Setup Checklist",
                subtitle = "Grant these permissions so Hanky works reliably",
                onDismiss = onDismiss
            )

            HankyCard(cornerRadius = 16.dp) {
                var needsDivider = false
                if (!hasUsageAccess) {
                    needsDivider = true
                    HankySettingRow(
                        icon = Icons.Default.Security,
                        iconTint = AccentRed,
                        title = "Usage Access",
                        subtitle = "Detect distraction apps during focus",
                        trailingContent = {
                            TextButton(onClick = onOpenUsageAccess) {
                                Text("Enable", color = AccentOrange, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
                if (!hasPhonePermission) {
                    if (needsDivider) HorizontalDivider(color = DividerColor)
                    needsDivider = true
                    HankySettingRow(
                        icon = Icons.Default.Phone,
                        iconTint = AccentOrange,
                        title = "Phone State",
                        subtitle = "Auto-pause timer during calls",
                        trailingContent = {
                            TextButton(onClick = onOpenAppSettings) {
                                Text("Enable", color = AccentOrange, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
                if (!hasNotificationPermission) {
                    if (needsDivider) HorizontalDivider(color = DividerColor)
                    needsDivider = true
                    HankySettingRow(
                        icon = Icons.Default.Notifications,
                        iconTint = AccentRed,
                        title = "Notifications",
                        subtitle = "Live timer, penalties, and wake alarms",
                        trailingContent = {
                            TextButton(onClick = onRequestNotificationPermission) {
                                Text("Enable", color = AccentOrange, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
                if (!canScheduleExactAlarms) {
                    if (needsDivider) HorizontalDivider(color = DividerColor)
                    HankySettingRow(
                        icon = Icons.Default.Alarm,
                        iconTint = AccentBlue,
                        title = "Alarms & Reminders",
                        subtitle = "Fire morning alarms and reminders on time",
                        trailingContent = {
                            TextButton(onClick = onOpenExactAlarmSettings) {
                                Text("Allow", color = AccentOrange, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun BlockedAppsBottomSheet(
    blockedApps: List<DistractionAppEntity>,
    isLoadingApps: Boolean,
    onRescan: () -> Unit,
    onToggleApp: (packageName: String, isBlocked: Boolean) -> Unit,
    onAddCustomApp: (packageName: String, appName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var showOnlyBlocked by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        snapshotFlow { searchQuery }
            .debounce(150L)
            .collect { debouncedQuery = it }
    }

    val blockedCount = remember(blockedApps) { blockedApps.count { it.isBlocked } }
    val filteredApps = remember(blockedApps, debouncedQuery, showOnlyBlocked) {
        blockedApps.filter { app ->
            val matchesSearch = debouncedQuery.isBlank() ||
                app.appName.contains(debouncedQuery, ignoreCase = true) ||
                app.packageName.contains(debouncedQuery, ignoreCase = true)
            val matchesFilter = !showOnlyBlocked || app.isBlocked
            matchesSearch && matchesFilter
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HankySheetHeader(
                title = "Blocked Apps",
                subtitle = "$blockedCount blocked · Opening one pauses & adds penalty",
                onDismiss = onDismiss,
                trailingAction = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRescan, enabled = !isLoadingApps) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { showAddCustomDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add Custom", tint = AccentOrange, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search installed apps...", fontSize = 13.5.sp, color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(19.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = hankyTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HankyPillChip(
                    label = "All (${blockedApps.size})",
                    selected = !showOnlyBlocked,
                    onClick = { showOnlyBlocked = false }
                )
                HankyPillChip(
                    label = "Blocked ($blockedCount)",
                    selected = showOnlyBlocked,
                    onClick = { showOnlyBlocked = true }
                )
            }

            if (isLoadingApps && blockedApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AccentOrange, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Scanning installed apps...", color = TextSecondary, fontSize = 13.sp)
                    }
                }
            } else if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            searchQuery.isNotBlank() -> "No apps match '$searchQuery'"
                            showOnlyBlocked -> "No apps blocked yet"
                            else -> "No apps found"
                        },
                        color = TextSecondary,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filteredApps,
                        key = { it.packageName },
                        contentType = { "blocked_app_row" }
                    ) { app ->
                        BlockedAppRow(
                            appName = app.appName,
                            packageName = app.packageName,
                            isBlocked = app.isBlocked,
                            onCheckedChange = { isChecked -> onToggleApp(app.packageName, isChecked) }
                        )
                    }
                }
            }
        }
    }

    if (showAddCustomDialog) {
        var customAppName by remember { mutableStateOf("") }
        var customPackageName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddCustomDialog = false },
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text("Add custom app", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 17.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter the display name and Android package ID.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = customAppName,
                        onValueChange = { customAppName = it },
                        label = { Text("App name (e.g. YouTube)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = hankyTextFieldColors()
                    )
                    OutlinedTextField(
                        value = customPackageName,
                        onValueChange = { customPackageName = it },
                        label = { Text("Package (e.g. com.google.android.youtube)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = hankyTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customPackageName.isNotBlank()) {
                            onAddCustomApp(customPackageName.trim(), customAppName.trim().ifBlank { customPackageName.trim() })
                            showAddCustomDialog = false
                        }
                    },
                    enabled = customPackageName.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = OnNeoPrimary)
                ) {
                    Text("Add & Block")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun BlockedAppRow(
    appName: String,
    packageName: String,
    isBlocked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NeoInset.copy(alpha = 0.55f))
            .border(1.dp, NeoBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appName,
                color = TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = packageName,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = isBlocked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnNeoPrimary,
                checkedTrackColor = AccentOrange,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = NeoInset
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepScheduleBottomSheet(
    context: Context,
    repo: HankyRepository,
    bedtimeHour: Int,
    bedtimeMinute: Int,
    wakeHour: Int,
    wakeMinute: Int,
    bedtimeAlarmEnabled: Boolean,
    customAlarmUri: String?,
    customAlarmTitle: String,
    isTestingWakeAlarm: Boolean,
    onPickSystemAlarm: () -> Unit,
    onPickCustomAlarmFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val sleepDurationMinutes = ActiveHoursCalculator.calculateSleepDurationMinutes(
        bedHour = bedtimeHour,
        bedMinute = bedtimeMinute,
        wakeHour = wakeHour,
        wakeMinute = wakeMinute
    )
    val hrs = sleepDurationMinutes / 60
    val mins = sleepDurationMinutes % 60
    val sleepDurationStr = if (mins == 0) "$hrs hrs sleep" else "${hrs}h ${mins}m sleep"

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HankySheetHeader(
                title = "Sleep & Morning Alarm",
                subtitle = sleepDurationStr,
                onDismiss = onDismiss
            )

            BedtimeStatusBanner(
                bedtimeHour = bedtimeHour,
                bedtimeMinute = bedtimeMinute,
                wakeHour = wakeHour,
                wakeMinute = wakeMinute
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScheduleTimeTile(
                    label = "Bedtime",
                    timeText = ActiveHoursCalculator.formatTime(bedtimeHour, bedtimeMinute),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        android.app.TimePickerDialog(
                            context,
                            { _, h, m ->
                                repo.preferences.updateSchedule(
                                    bedHour = h,
                                    bedMinute = m,
                                    wakeHour = wakeHour,
                                    wakeMinute = wakeMinute
                                )
                                com.theadditya.hanky.service.BedtimeAlarmManager.scheduleWakeAlarm(context)
                                com.theadditya.hanky.service.MidnightRolloverReceiver.scheduleWindDownCheck(context)
                                com.theadditya.hanky.service.InactivityReminderManager.scheduleInactivityAlarm(context)
                                com.theadditya.hanky.service.DailyPlanningReminderManager.scheduleNextPlanningReminder(context)
                            },
                            bedtimeHour,
                            bedtimeMinute,
                            false
                        ).show()
                    }
                )
                ScheduleTimeTile(
                    label = "Wake Up",
                    timeText = ActiveHoursCalculator.formatTime(wakeHour, wakeMinute),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        android.app.TimePickerDialog(
                            context,
                            { _, h, m ->
                                repo.preferences.updateSchedule(
                                    bedHour = bedtimeHour,
                                    bedMinute = bedtimeMinute,
                                    wakeHour = h,
                                    wakeMinute = m
                                )
                                com.theadditya.hanky.service.BedtimeAlarmManager.scheduleWakeAlarm(context)
                                com.theadditya.hanky.service.InactivityReminderManager.scheduleInactivityAlarm(context)
                                com.theadditya.hanky.service.DailyPlanningReminderManager.scheduleNextPlanningReminder(context)
                            },
                            wakeHour,
                            wakeMinute,
                            false
                        ).show()
                    }
                )
            }

            HankyCard(cornerRadius = 14.dp, containerColor = NeoInset.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Morning Alarm", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                        Text(
                            text = "Rings at ${ActiveHoursCalculator.formatTime(wakeHour, wakeMinute)}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = bedtimeAlarmEnabled,
                        onCheckedChange = { enabled ->
                            repo.preferences.setBedtimeAlarmEnabled(enabled)
                            if (enabled) {
                                com.theadditya.hanky.service.BedtimeAlarmManager.scheduleWakeAlarm(context)
                            } else {
                                com.theadditya.hanky.service.BedtimeAlarmManager.cancelWakeAlarm(context)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnNeoPrimary,
                            checkedTrackColor = AccentBlue
                        )
                    )
                }
            }

            HankyCard(cornerRadius = 14.dp, containerColor = NeoInset.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Alarm tone", color = TextSecondary, fontSize = 11.sp)
                                Text(
                                    text = customAlarmTitle,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (customAlarmUri != null) {
                            TextButton(onClick = {
                                ToneStorageHelper.clearCachedTone(context, "alarm_tone")
                                repo.preferences.setCustomAlarmTone(null, null)
                            }) {
                                Text("Reset", fontSize = 12.sp, color = TextSecondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickSystemAlarm,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder)
                        ) {
                            Text("System Alarms", fontSize = 12.sp, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onPickCustomAlarmFile,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder)
                        ) {
                            Text("Audio File", fontSize = 12.sp, color = TextPrimary)
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            if (isTestingWakeAlarm) {
                                com.theadditya.hanky.service.BedtimeAlarmReceiver.stopActiveRingtone(context)
                            } else {
                                val testIntent = Intent(context, com.theadditya.hanky.service.BedtimeAlarmReceiver::class.java).apply {
                                    action = com.theadditya.hanky.service.BedtimeAlarmReceiver.ACTION_TEST_WAKE_ALARM
                                }
                                context.sendBroadcast(testIntent)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isTestingWakeAlarm) AccentRed.copy(alpha = 0.15f) else AccentBlue.copy(alpha = 0.14f),
                            contentColor = if (isTestingWakeAlarm) AccentRed else AccentBlue
                        )
                    ) {
                        Icon(
                            if (isTestingWakeAlarm) Icons.Default.Stop else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isTestingWakeAlarm) "Stop Alarm" else "Test Alarm", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleTimeTile(
    label: String,
    timeText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .hankyInteractive(cornerRadius = 14.dp, pressScale = 0.97f, onClick = onClick)
            .background(NeoInset)
            .border(1.dp, NeoBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(label, fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(timeText, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text("Tap to change", fontSize = 11.sp, color = AccentBlue, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BedtimeStatusBanner(
    bedtimeHour: Int,
    bedtimeMinute: Int,
    wakeHour: Int,
    wakeMinute: Int
) {
    var currentTime by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000L)
            currentTime = Calendar.getInstance()
        }
    }

    val isSleepingNow = ActiveHoursCalculator.isWithinBedtime(
        nowHour = currentTime.get(Calendar.HOUR_OF_DAY),
        nowMinute = currentTime.get(Calendar.MINUTE),
        bedHour = bedtimeHour,
        bedMinute = bedtimeMinute,
        wakeHour = wakeHour,
        wakeMinute = wakeMinute
    )

    val accent = if (isSleepingNow) AccentBlue else AccentGreen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isSleepingNow) Icons.Default.Bedtime else Icons.Default.WbSunny,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isSleepingNow) {
                "Sleep window · Reminders paused until ${ActiveHoursCalculator.formatTime(wakeHour, wakeMinute)}"
            } else {
                "Active hours · Reminders active until ${ActiveHoursCalculator.formatTime(bedtimeHour, bedtimeMinute)}"
            },
            fontSize = 12.5.sp,
            color = TextPrimary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersBottomSheet(
    context: Context,
    repo: HankyRepository,
    inactivityReminderEnabled: Boolean,
    inactivityIntervalMinutes: Int,
    isNotificationMuted: Boolean,
    onRefreshMutedState: () -> Boolean,
    customNotificationUri: String?,
    customNotificationTitle: String,
    isTestingNotifTone: Boolean,
    onPickSystemNotifTone: () -> Unit,
    onPickCustomNotifFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HankySheetHeader(
                title = "Reminders & Chimes",
                subtitle = "Nudges during waking hours when no task is active",
                onDismiss = onDismiss
            )

            HankyCard(cornerRadius = 14.dp, containerColor = NeoInset.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Inactivity Reminders", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                        Text("Alerts when idle during waking hours", color = TextSecondary, fontSize = 12.sp)
                    }
                    Switch(
                        checked = inactivityReminderEnabled,
                        onCheckedChange = { enabled ->
                            repo.preferences.setInactivityReminderEnabled(enabled)
                            if (enabled) {
                                com.theadditya.hanky.service.InactivityReminderManager.scheduleInactivityAlarm(context)
                                com.theadditya.hanky.service.DailyPlanningReminderManager.scheduleNextPlanningReminder(context)
                            } else {
                                com.theadditya.hanky.service.InactivityReminderManager.cancelInactivityAlarm(context)
                                com.theadditya.hanky.service.DailyPlanningReminderManager.cancelPlanningReminders(context)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnNeoPrimary,
                            checkedTrackColor = AccentOrange
                        )
                    )
                }
            }

            if (inactivityReminderEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reminder Interval", color = TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val intervalOptions = listOf(30 to "30m", 60 to "60m", 90 to "90m", 120 to "2h")
                        intervalOptions.forEach { (mins, label) ->
                            HankyPillChip(
                                label = label,
                                selected = inactivityIntervalMinutes == mins,
                                onClick = {
                                    repo.preferences.setInactivityIntervalMinutes(mins)
                                    com.theadditya.hanky.service.InactivityReminderManager.scheduleInactivityAlarm(
                                        context,
                                        mins * 60_000L
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (isNotificationMuted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentOrange.copy(alpha = 0.1f))
                        .border(1.dp, AccentOrange.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Device is on Vibrate or Notification volume is 0. Test previews use Media volume.",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            HankyCard(cornerRadius = 14.dp, containerColor = NeoInset.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Alert tone", color = TextSecondary, fontSize = 11.sp)
                                Text(
                                    text = customNotificationTitle,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                if (isTestingNotifTone) {
                                    com.theadditya.hanky.service.InactivityReceiver.stopActiveRingtone(context)
                                } else {
                                    val muted = onRefreshMutedState()
                                    if (muted && com.theadditya.hanky.service.AlarmSoundController.isMediaAudioMuted(context)) {
                                        android.widget.Toast.makeText(context, "Both Notification and Media volumes are muted.", android.widget.Toast.LENGTH_SHORT).show()
                                    } else if (muted) {
                                        android.widget.Toast.makeText(context, "Notification volume muted — previewing over Media volume.", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                    com.theadditya.hanky.service.InactivityReminderManager.triggerTestChime(context)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isTestingNotifTone) AccentRed.copy(alpha = 0.15f) else AccentOrange.copy(alpha = 0.14f),
                                contentColor = if (isTestingNotifTone) AccentRed else AccentOrange
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(if (isTestingNotifTone) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isTestingNotifTone) "Stop" else "Test", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickSystemNotifTone,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder)
                        ) {
                            Text("System Tones", fontSize = 12.sp, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onPickCustomNotifFile,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder)
                        ) {
                            Text("Audio File", fontSize = 12.sp, color = TextPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val muted = onRefreshMutedState()
                                if (muted && com.theadditya.hanky.service.AlarmSoundController.isMediaAudioMuted(context)) {
                                    android.widget.Toast.makeText(context, "Both Notification and Media volumes are muted.", android.widget.Toast.LENGTH_SHORT).show()
                                }
                                val testPlanIntent = Intent(context, com.theadditya.hanky.service.DailyPlanningReceiver::class.java).apply {
                                    action = com.theadditya.hanky.service.DailyPlanningReceiver.ACTION_TEST_PLANNING
                                }
                                context.sendBroadcast(testPlanIntent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder)
                        ) {
                            Text("Test Reminder", fontSize = 12.sp, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { PermissionUtils.openAppNotificationSettings(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder)
                        ) {
                            Text("OS Channels", fontSize = 12.sp, color = TextPrimary)
                        }
                    }

                    if (customNotificationUri != null) {
                        TextButton(
                            onClick = {
                                ToneStorageHelper.clearCachedTone(context, "notif_tone")
                                repo.preferences.setCustomNotificationTone(null, null)
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset to Default Notification", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
