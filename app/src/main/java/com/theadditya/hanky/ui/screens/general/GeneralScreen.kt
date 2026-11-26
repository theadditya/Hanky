package com.theadditya.hanky.ui.screens.general

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import com.theadditya.hanky.ui.components.neoBrutalBox
import com.theadditya.hanky.ui.components.neoBrutalShadow

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.DistractionAppEntity
import com.theadditya.hanky.ui.theme.*
import com.theadditya.hanky.util.ActiveHoursCalculator
import com.theadditya.hanky.util.PermissionUtils
import com.theadditya.hanky.util.ToneStorageHelper
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GeneralScreen() {
    val context = LocalContext.current
    val repo = HankyApplication.instance.repository
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val wakeHour by repo.preferences.wakeHour.collectAsState(initial = repo.preferences.cachedWakeHour)
    val wakeMinute by repo.preferences.wakeMinute.collectAsState(initial = repo.preferences.cachedWakeMinute)
    val bedtimeHour by repo.preferences.bedtimeHour.collectAsState(initial = repo.preferences.cachedBedtimeHour)
    val bedtimeMinute by repo.preferences.bedtimeMinute.collectAsState(initial = repo.preferences.cachedBedtimeMinute)
    val bedtimeAlarmEnabled by repo.preferences.bedtimeAlarmEnabled.collectAsState(initial = repo.preferences.cachedBedtimeAlarmEnabled)
    val sleepHours by repo.preferences.sleepHours.collectAsState(initial = repo.preferences.cachedSleepHours)
    val inactivityReminderEnabled by repo.preferences.inactivityReminderEnabled.collectAsState(initial = repo.preferences.cachedInactivityReminderEnabled)
    val inactivityIntervalMinutes by repo.preferences.inactivityIntervalMinutes.collectAsState(initial = repo.preferences.cachedInactivityIntervalMinutes)
    val notificationPersonaId by repo.preferences.notificationPersona.collectAsState(initial = repo.preferences.cachedNotificationPersona)
    val selectedPersona = com.theadditya.hanky.service.NotificationPersona.fromId(notificationPersonaId)

    var showMessageListDialog by remember { mutableStateOf(false) }

    val blockedApps by repo.getAllDistractionApps().collectAsState(initial = emptyList())
    val customAlarmUri by repo.preferences.customAlarmUri.collectAsState(initial = repo.preferences.cachedCustomAlarmUri)
    val customAlarmTitle by repo.preferences.customAlarmTitle.collectAsState(initial = repo.preferences.cachedCustomAlarmTitle)
    val customNotificationUri by repo.preferences.customNotificationUri.collectAsState(initial = repo.preferences.cachedCustomNotificationUri)
    val customNotificationTitle by repo.preferences.customNotificationTitle.collectAsState(initial = repo.preferences.cachedCustomNotificationTitle)

    val playbackMode by com.theadditya.hanky.service.AlarmSoundController.playbackMode.collectAsState()
    val isTestingNotifTone = playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.TESTING_NOTIFICATION ||
        playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.ACTIVE_NOTIFICATION
    val isTestingWakeAlarm = playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.TESTING_ALARM ||
        playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.ACTIVE_ALARM

    fun resolveAudioDisplayName(uri: Uri, fallback: String): String {
        var displayName: String? = null
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    displayName = cursor.getString(nameIndex)
                }
            }
        }
        return displayName ?: fallback
    }

    // System Notification Tone Picker (TYPE_NOTIFICATION only)
    val notificationTonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri == null || RingtoneManager.isDefault(uri) || uri == Settings.System.DEFAULT_NOTIFICATION_URI) {
                ToneStorageHelper.clearCachedTone(context, "notif_tone")
                repo.preferences.setCustomNotificationTone(null, null)
            } else {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: resolveAudioDisplayName(uri, "Custom Notification Tone")
                if (ToneStorageHelper.shouldCopyUriToLocalStorage(uri, isFromDocumentPicker = false)) {
                    scope.launch {
                        val localUri = ToneStorageHelper.copyToneToAppStorage(context, uri, "notif_tone")
                        repo.preferences.setCustomNotificationTone((localUri ?: uri).toString(), title)
                    }
                } else {
                    ToneStorageHelper.clearCachedTone(context, "notif_tone")
                    repo.preferences.setCustomNotificationTone(uri.toString(), title)
                }
            }
        }
    }

    // Custom Notification Audio Picker (OpenDocument + local copy for guaranteed reboot persistence)
    val notificationAudioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val finalTitle = resolveAudioDisplayName(uri, "Custom Notification Audio")
            scope.launch {
                val localUri = ToneStorageHelper.copyToneToAppStorage(context, uri, "notif_tone")
                repo.preferences.setCustomNotificationTone((localUri ?: uri).toString(), finalTitle)
            }
        }
    }

    // System Alarm Tone Picker (TYPE_ALARM only — never TYPE_RINGTONE)
    val alarmTonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri == null || RingtoneManager.isDefault(uri) || uri == Settings.System.DEFAULT_ALARM_ALERT_URI) {
                ToneStorageHelper.clearCachedTone(context, "alarm_tone")
                repo.preferences.setCustomAlarmTone(null, null)
            } else {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: resolveAudioDisplayName(uri, "Custom Alarm Tone")
                if (ToneStorageHelper.shouldCopyUriToLocalStorage(uri, isFromDocumentPicker = false)) {
                    scope.launch {
                        val localUri = ToneStorageHelper.copyToneToAppStorage(context, uri, "alarm_tone")
                        repo.preferences.setCustomAlarmTone((localUri ?: uri).toString(), title)
                    }
                } else {
                    ToneStorageHelper.clearCachedTone(context, "alarm_tone")
                    repo.preferences.setCustomAlarmTone(uri.toString(), title)
                }
            }
        }
    }

    // Custom Alarm Audio Picker (OpenDocument + local copy for guaranteed reboot persistence)
    val alarmAudioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val finalTitle = resolveAudioDisplayName(uri, "Custom Alarm Audio")
            scope.launch {
                val localUri = ToneStorageHelper.copyToneToAppStorage(context, uri, "alarm_tone")
                repo.preferences.setCustomAlarmTone((localUri ?: uri).toString(), finalTitle)
            }
        }
    }

    // Initialize directly with synchronous real system permission check to eliminate banner flash
    var hasUsageAccess by remember { mutableStateOf(PermissionUtils.hasUsageAccess(context)) }
    var hasPhonePermission by remember { mutableStateOf(PermissionUtils.hasPhonePermission(context)) }
    var hasNotificationPermission by remember { mutableStateOf(PermissionUtils.hasNotificationPermission(context)) }
    var canScheduleExactAlarms by remember { mutableStateOf(PermissionUtils.canScheduleExactAlarms(context)) }
    var isNotificationMuted by remember {
        mutableStateOf(com.theadditya.hanky.service.AlarmSoundController.isNotificationAudioMuted(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted && PermissionUtils.hasNotificationPermission(context)
        if (!granted) {
            PermissionUtils.openAppNotificationSettings(context)
        }
    }

    var isLoadingApps by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOnlyBlocked by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var rescanTrigger by remember { mutableIntStateOf(0) }

    // Re-verify permissions dynamically on resume when returning from settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = PermissionUtils.hasUsageAccess(context)
                hasPhonePermission = PermissionUtils.hasPhonePermission(context)
                hasNotificationPermission = PermissionUtils.hasNotificationPermission(context)
                canScheduleExactAlarms = PermissionUtils.canScheduleExactAlarms(context)
                isNotificationMuted = com.theadditya.hanky.service.AlarmSoundController.isNotificationAudioMuted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Scan installed apps only when DB cache is empty or user explicitly taps Rescan
    LaunchedEffect(rescanTrigger) {
        if (rescanTrigger == 0 && blockedApps.isNotEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            isLoadingApps = true
            try {
                val pm = context.packageManager

                val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val launcherApps = pm.queryIntentActivities(launcherIntent, 0)
                val launcherPackages = launcherApps.mapNotNull { it.activityInfo?.packageName }.toSet()

                val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                val nonSystemPackages = installedApps.filter {
                    (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                }.map { it.packageName }.toSet()

                val commonPackages = setOf(
                    "com.google.android.youtube",
                    "com.instagram.android",
                    "com.twitter.android",
                    "com.zhiliaoapp.musically",
                    "com.reddit.frontpage",
                    "com.facebook.katana",
                    "com.snapchat.android",
                    "com.netflix.mediaclient",
                    "com.discord"
                )

                val allPackages = (launcherPackages + nonSystemPackages + commonPackages) - context.packageName

                val discoveredApps = allPackages.mapNotNull { pkg ->
                    try {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        val label = pm.getApplicationLabel(appInfo).toString()
                        DistractionAppEntity(
                            packageName = pkg,
                            appName = label,
                            isBlocked = false
                        )
                    } catch (e: Exception) {
                        null
                    }
                }

                if (discoveredApps.isNotEmpty()) {
                    repo.populateInstalledAppsIfEmpty(discoveredApps)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoadingApps = false
            }
        }
    }

    val blockedCount = remember(blockedApps) { blockedApps.count { it.isBlocked } }
    val filteredApps = remember(blockedApps, searchQuery, showOnlyBlocked) {
        blockedApps.filter { app ->
            val matchesSearch = searchQuery.isBlank() ||
                    app.appName.contains(searchQuery, ignoreCase = true) ||
                    app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = !showOnlyBlocked || app.isBlocked
            matchesSearch && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header
        item {
            Text(
                text = "General",
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = TextPrimary
            )
        }

        // 2. Permission Card (Usage Access)
        if (!hasUsageAccess) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, AccentRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = AccentRed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Usage Access",
                                fontWeight = FontWeight.Bold,
                                color = AccentRed,
                                fontSize = 14.sp
                            )
                            Text(
                                "Required for app tracking.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                        ) {
                            Text("Enable", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 3. Permission Card (Phone Access)
        if (!hasPhonePermission) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentOrange.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, AccentOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = AccentOrange)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Phone Access",
                                fontWeight = FontWeight.Bold,
                                color = AccentOrange,
                                fontSize = 14.sp
                            )
                            Text(
                                "Auto-pause during phone calls.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = android.net.Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                        ) {
                            Text("Enable", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 3.5 Permission Card (Notifications)
        if (!hasNotificationPermission) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.18f)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, AccentRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = AccentRed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Notifications Disabled",
                                fontWeight = FontWeight.Bold,
                                color = AccentRed,
                                fontSize = 14.sp
                            )
                            Text(
                                "Required for focus timer, penalties, and wake-up alarms.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    PermissionUtils.openAppNotificationSettings(context)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                        ) {
                            Text("Enable", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 3.6 Permission Card (Exact Alarms on Android 12+)
        if (!canScheduleExactAlarms) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentOrange.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, AccentOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Alarm, contentDescription = null, tint = AccentOrange)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Alarms & Reminders",
                                fontWeight = FontWeight.Bold,
                                color = AccentOrange,
                                fontSize = 14.sp
                            )
                            Text(
                                "Allow exact alarms so reminders & morning alarms fire on time.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = { PermissionUtils.openExactAlarmSettings(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                        ) {
                            Text("Allow", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 4. Appearance: Theme Mode & Color Palette
        item {
            com.theadditya.hanky.ui.components.ThemeAndPaletteSelectorCard()
        }

        // 5. Sleep Schedule & Bedtime Alarm Card
        item(key = "bedtime_card") {
            val sleepDurationMinutes = ActiveHoursCalculator.calculateSleepDurationMinutes(
                bedHour = bedtimeHour,
                bedMinute = bedtimeMinute,
                wakeHour = wakeHour,
                wakeMinute = wakeMinute
            )
            val sleepDurationHours = sleepDurationMinutes / 60
            val sleepDurationRemMinutes = sleepDurationMinutes % 60
            val sleepDurationStr = if (sleepDurationRemMinutes == 0) {
                "$sleepDurationHours hrs"
            } else {
                "${sleepDurationHours}h ${sleepDurationRemMinutes}m"
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, NeoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, tint = AccentBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Bedtime & Sleep Alarm",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 15.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentBlue.copy(alpha = 0.15f))
                                .border(BorderStroke(1.dp, AccentBlue), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = sleepDurationStr,
                                fontWeight = FontWeight.Bold,
                                color = AccentBlue,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Isolated 10-second clock banner so GeneralScreen never recomposes every 10s
                    BedtimeStatusBanner(
                        bedtimeHour = bedtimeHour,
                        bedtimeMinute = bedtimeMinute,
                        wakeHour = wakeHour,
                        wakeMinute = wakeMinute
                    )

                    // Time Selection Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Bedtime Tile
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NeoInset)
                                .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(14.dp))
                                .clickable {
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
                                            com.theadditya.hanky.service.InactivityReminderManager.scheduleInactivityAlarm(context)
                                            com.theadditya.hanky.service.DailyPlanningReminderManager.scheduleNextPlanningReminder(context)
                                        },
                                        bedtimeHour,
                                        bedtimeMinute,
                                        false
                                    ).show()
                                }
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = "BEDTIME (START)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ActiveHoursCalculator.formatTime(bedtimeHour, bedtimeMinute),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Tap to set",
                                    fontSize = 10.sp,
                                    color = AccentBlue,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Wake-up Alarm Tile
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NeoInset)
                                .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(14.dp))
                                .clickable {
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
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = "WAKE UP (ALARM)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ActiveHoursCalculator.formatTime(wakeHour, wakeMinute),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Tap to set",
                                    fontSize = 10.sp,
                                    color = AccentBlue,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Wake-Up Alarm Switch Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeoInset)
                            .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "Wake-Up Alarm",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                "Sounds alarm notification at ${ActiveHoursCalculator.formatTime(wakeHour, wakeMinute)} to wake you up",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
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
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AccentBlue,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = NeoBorder
                            )
                        )
                    }

                    // Active Wake Alarm Tone Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeoInset)
                            .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "WAKE-UP ALARM TONE",
                                    color = AccentBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = customAlarmTitle,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (customAlarmUri != null) {
                            TextButton(
                                onClick = {
                                    ToneStorageHelper.clearCachedTone(context, "alarm_tone")
                                    repo.preferences.setCustomAlarmTone(null, null)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("Reset", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_ALARM_ALERT_URI)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Morning Alarm Tone")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    if (!customAlarmUri.isNullOrBlank()) {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(customAlarmUri))
                                    }
                                }
                                alarmTonePickerLauncher.launch(intent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CardBackground,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("System Alarms", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { alarmAudioFilePickerLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeoBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CardBackground,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentGreen)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Alarm Audio", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    // Test / Stop Morning Wake-Up Alarm Button (synchronized with live AlarmSoundController)
                    OutlinedButton(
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
                        border = BorderStroke(1.dp, if (isTestingWakeAlarm) AccentRed else NeoBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isTestingWakeAlarm) AccentRed.copy(alpha = 0.16f) else Color.Transparent,
                            contentColor = if (isTestingWakeAlarm) AccentRed else TextPrimary
                        )
                    ) {
                        Icon(
                            if (isTestingWakeAlarm) Icons.Default.Stop else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isTestingWakeAlarm) AccentRed else AccentBlue
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isTestingWakeAlarm) "Stop Morning Wake Alarm" else "Test Morning Wake Alarm",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 6. Notifications, Style & Notification Tone Card
        item(key = "notifications_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, NeoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header + Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AccentOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Notifications & Focus Nudges",
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 15.sp
                                )
                                Text(
                                    "Only rings for unfinished tasks · 0 tasks = max 2 gentle checks/day",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            }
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
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AccentOrange,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = NeoBorder
                            )
                        )
                    }

                    // Reminder Interval Chips (when enabled)
                    if (inactivityReminderEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "NUDGE INTERVAL (WHEN TASKS ARE PENDING)",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val intervalOptions = listOf(30 to "30m", 60 to "60m", 90 to "90m", 120 to "2h")
                                intervalOptions.forEach { (mins, label) ->
                                    val isSelected = inactivityIntervalMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) AccentOrange.copy(alpha = 0.2f) else NeoInset)
                                            .border(
                                                BorderStroke(1.dp, if (isSelected) AccentOrange else NeoBorder),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                repo.preferences.setInactivityIntervalMinutes(mins)
                                                com.theadditya.hanky.service.InactivityReminderManager.scheduleInactivityAlarm(
                                                    context,
                                                    mins * 60_000L
                                                )
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) AccentOrange else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = NeoBorder.copy(alpha = 0.5f))

                    // Selectable Notification Style List
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "NOTIFICATION PERSONALITY",
                                    color = AccentBlue,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                            }
                            TextButton(
                                onClick = { showMessageListDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Browse Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                            }
                        }

                        com.theadditya.hanky.service.NotificationPersona.entries.forEach { persona ->
                            val isSelected = selectedPersona == persona
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) AccentOrange.copy(alpha = 0.14f) else NeoInset)
                                    .border(
                                        BorderStroke(1.dp, if (isSelected) AccentOrange else NeoBorder),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        repo.preferences.setNotificationPersona(persona.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = personaIcon(persona),
                                        contentDescription = null,
                                        tint = if (isSelected) AccentOrange else AccentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = persona.displayName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isSelected) AccentOrange else TextPrimary
                                        )
                                        Text(
                                            text = persona.tagline,
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = AccentOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = NeoBorder.copy(alpha = 0.5f))

                    if (isNotificationMuted) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AccentOrange.copy(alpha = 0.12f))
                                .border(BorderStroke(1.dp, AccentOrange), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Device is on Vibrate or Notification volume is 0. Background alerts stay silent; Test previews use Media volume.",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    // Active Notification Tone Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeoInset)
                            .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = AccentOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "NOTIFICATION TONE",
                                    color = AccentOrange,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = customNotificationTitle,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Preview / Stop Button (live AlarmSoundController state)
                        FilledTonalButton(
                            onClick = {
                                if (isTestingNotifTone) {
                                    com.theadditya.hanky.service.InactivityReceiver.stopActiveRingtone(context)
                                } else {
                                    isNotificationMuted = com.theadditya.hanky.service.AlarmSoundController.isNotificationAudioMuted(context)
                                    if (isNotificationMuted && com.theadditya.hanky.service.AlarmSoundController.isMediaAudioMuted(context)) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Both Notification and Media volumes are muted.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else if (isNotificationMuted) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Notification volume muted — previewing over Media volume.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    com.theadditya.hanky.service.InactivityReminderManager.triggerTestChime(context)
                                }
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isTestingNotifTone) AccentRed else AccentOrange.copy(alpha = 0.15f),
                                contentColor = if (isTestingNotifTone) Color.White else AccentOrange
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                if (isTestingNotifTone) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isTestingNotifTone) "Stop" else "Test",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Action Buttons Row: System Notifications & Audio File
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_NOTIFICATION_URI)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Notification Tone")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    if (!customNotificationUri.isNullOrBlank()) {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(customNotificationUri))
                                    }
                                }
                                notificationTonePickerLauncher.launch(intent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeoBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CardBackground,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("System Tones", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { notificationAudioFilePickerLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeoBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CardBackground,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentGreen)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Audio File", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    // Preview 0-Task Alert & System Channels Shortcut Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                isNotificationMuted = com.theadditya.hanky.service.AlarmSoundController.isNotificationAudioMuted(context)
                                if (isNotificationMuted && com.theadditya.hanky.service.AlarmSoundController.isMediaAudioMuted(context)) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Both Notification and Media volumes are muted.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else if (isNotificationMuted) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Notification volume muted — previewing 0-task nudge over Media volume.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                                val testPlanIntent = Intent(context, com.theadditya.hanky.service.DailyPlanningReceiver::class.java).apply {
                                    action = com.theadditya.hanky.service.DailyPlanningReceiver.ACTION_TEST_PLANNING
                                }
                                context.sendBroadcast(testPlanIntent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeoBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 9.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentOrange)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test 0-Task Nudge", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { PermissionUtils.openAppNotificationSettings(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeoBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 9.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Channel Settings", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    // Reset to Default Notification option (if custom tone is set)
                    if (customNotificationUri != null) {
                        TextButton(
                            onClick = {
                                ToneStorageHelper.clearCachedTone(context, "notif_tone")
                                repo.preferences.setCustomNotificationTone(null, null)
                            },
                            modifier = Modifier.align(Alignment.End),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset to Default Notification", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // 7. Blocked Apps Section Header, Search & Dedicated Scrollable Box
        item(key = "blocked_apps") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Block, contentDescription = null, tint = AccentOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Blocked Apps",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { rescanTrigger += 1 },
                            enabled = !isLoadingApps
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan Installed Apps", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        TextButton(
                            onClick = { showAddCustomDialog = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = AccentOrange)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps...", fontSize = 13.sp, color = TextSecondary) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = TextSecondary, modifier = Modifier.size(20.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = NeoBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentOrange
                    )
                )

                // Filter Chips Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showOnlyBlocked,
                        onClick = { showOnlyBlocked = false },
                        label = { Text("All (${blockedApps.size})", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentOrange.copy(alpha = 0.2f),
                            selectedLabelColor = AccentOrange
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = !showOnlyBlocked,
                            borderColor = NeoBorder,
                            selectedBorderColor = AccentOrange,
                            borderWidth = 1.dp
                        )
                    )
                    FilterChip(
                        selected = showOnlyBlocked,
                        onClick = { showOnlyBlocked = true },
                        label = { Text("Blocked ($blockedCount)", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentOrange.copy(alpha = 0.2f),
                            selectedLabelColor = AccentOrange
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = showOnlyBlocked,
                            borderColor = NeoBorder,
                            selectedBorderColor = AccentOrange,
                            borderWidth = 1.dp
                        )
                    )
                }

                // Dedicated Scrollable Neo-Brutalist Box for Blocked Apps
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .neoBrutalBox(
                            backgroundColor = SurfaceDark,
                            borderColor = NeoBorder,
                            shadowColor = NeoShadow,
                            borderWidth = 1.5.dp,
                            shadowOffset = 3.dp,
                            cornerRadius = 18.dp
                        )
                        .padding(8.dp)
                ) {
                    if (isLoadingApps && blockedApps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = AccentOrange, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Scanning installed apps...", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    } else if (filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "No apps match '$searchQuery'"
                                } else if (showOnlyBlocked) {
                                    "No apps blocked yet"
                                } else {
                                    "No apps found"
                                },
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, NeoBorder.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.appName,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.5.sp
                                            )
                                            Text(
                                                text = app.packageName,
                                                color = TextSecondary,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = app.isBlocked,
                                            onCheckedChange = { isChecked ->
                                                scope.launch {
                                                    repo.updateDistractionApp(app.packageName, isChecked)
                                                }
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = AccentOrange,
                                                checkedTrackColor = AccentOrange.copy(alpha = 0.5f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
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
            shape = RoundedCornerShape(20.dp),
            title = {
                Text("Add Distraction App", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 18.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Enter the app name and package name to block during focus sessions.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = customAppName,
                        onValueChange = { customAppName = it },
                        label = { Text("App Name (e.g. YouTube)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentOrange,
                            cursorColor = AccentOrange
                        )
                    )
                    OutlinedTextField(
                        value = customPackageName,
                        onValueChange = { customPackageName = it },
                        label = { Text("Package Name (e.g. com.google.android.youtube)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentOrange,
                            cursorColor = AccentOrange
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customPackageName.isNotBlank()) {
                            scope.launch {
                                repo.addCustomDistractionApp(
                                    customPackageName,
                                    customAppName.ifBlank { customPackageName }
                                )
                                showAddCustomDialog = false
                            }
                        }
                    },
                    enabled = customPackageName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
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

    if (showMessageListDialog) {
        val sampleList = remember(selectedPersona) {
            com.theadditya.hanky.service.NotificationCopyRegistry.getSampleListForPersona(selectedPersona)
        }
        AlertDialog(
            onDismissRequest = { showMessageListDialog = false },
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = personaIcon(selectedPersona),
                        contentDescription = null,
                        tint = AccentOrange,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "${selectedPersona.displayName} Copy",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 17.sp
                        )
                        Text(
                            "Sample alerts across all notification types",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sampleList.forEach { (category, copy) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeoInset)
                                .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = category.label.uppercase(),
                                color = AccentOrange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = copy.title,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = copy.body,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        com.theadditya.hanky.service.InactivityReminderManager.triggerTestChime(context)
                        showMessageListDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                ) {
                    Text("Send Live Preview")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMessageListDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

private fun personaIcon(persona: com.theadditya.hanky.service.NotificationPersona): ImageVector {
    return when (persona) {
        com.theadditya.hanky.service.NotificationPersona.SHARP_PRO -> Icons.Default.TrackChanges
        com.theadditya.hanky.service.NotificationPersona.WITTY_COACH -> Icons.Default.Bolt
        com.theadditya.hanky.service.NotificationPersona.DRILL_SERGEANT -> Icons.Default.Whatshot
        com.theadditya.hanky.service.NotificationPersona.CALM_MENTOR -> Icons.Default.Spa
        com.theadditya.hanky.service.NotificationPersona.DYNAMIC_SHUFFLE -> Icons.Default.Shuffle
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

    if (isSleepingNow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AccentBlue.copy(alpha = 0.12f))
                .border(BorderStroke(1.5.dp, AccentBlue), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Bedtime, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    "BEDTIME ACTIVE NOW",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = AccentBlue,
                    letterSpacing = 0.6.sp
                )
                Text(
                    "Inactivity nudges are paused. Wake alarm set for ${ActiveHoursCalculator.formatTime(wakeHour, wakeMinute)}.",
                    fontSize = 12.sp,
                    color = TextPrimary,
                    lineHeight = 16.sp
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AccentGreen.copy(alpha = 0.12f))
                .border(BorderStroke(1.5.dp, AccentGreen), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.WbSunny, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    "ACTIVE DAYTIME HOURS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = AccentGreen,
                    letterSpacing = 0.6.sp
                )
                Text(
                    "Focus nudges active until ${ActiveHoursCalculator.formatTime(bedtimeHour, bedtimeMinute)} bedtime.",
                    fontSize = 12.sp,
                    color = TextPrimary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
