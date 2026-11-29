package com.theadditya.hanky.ui.screens.general

import android.Manifest
import android.app.Activity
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.DistractionAppEntity
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.HankySectionHeader
import com.theadditya.hanky.ui.components.HankySettingRow
import com.theadditya.hanky.ui.components.ThemeAndPaletteSelectorCard
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.theme.*
import com.theadditya.hanky.util.ActiveHoursCalculator
import com.theadditya.hanky.util.PermissionUtils
import com.theadditya.hanky.util.ToneStorageHelper
import kotlinx.coroutines.Dispatchers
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
    val inactivityReminderEnabled by repo.preferences.inactivityReminderEnabled.collectAsState(initial = repo.preferences.cachedInactivityReminderEnabled)
    val inactivityIntervalMinutes by repo.preferences.inactivityIntervalMinutes.collectAsState(initial = repo.preferences.cachedInactivityIntervalMinutes)

    val blockedApps by repo.distractionAppsState.collectAsState()
    val customAlarmUri by repo.preferences.customAlarmUri.collectAsState(initial = repo.preferences.cachedCustomAlarmUri)
    val customAlarmTitle by repo.preferences.customAlarmTitle.collectAsState(initial = repo.preferences.cachedCustomAlarmTitle)
    val customNotificationUri by repo.preferences.customNotificationUri.collectAsState(initial = repo.preferences.cachedCustomNotificationUri)
    val customNotificationTitle by repo.preferences.customNotificationTitle.collectAsState(initial = repo.preferences.cachedCustomNotificationTitle)

    val wakeAlarmState by com.theadditya.hanky.service.WakeAlarmService.alarmState.collectAsState()
    val playbackMode by com.theadditya.hanky.service.AlarmSoundController.playbackMode.collectAsState()
    val isTestingNotifTone = playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.TESTING_NOTIFICATION ||
        playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.ACTIVE_NOTIFICATION
    val isTestingWakeAlarm = wakeAlarmState is com.theadditya.hanky.service.WakeAlarmService.WakeAlarmState.Ringing ||
        playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.TESTING_ALARM ||
        playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.ACTIVE_ALARM

    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showBlockedAppsSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showRemindersSheet by remember { mutableStateOf(false) }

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

    val notificationAudioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val finalTitle = resolveAudioDisplayName(uri, "Custom Notification Audio")
            scope.launch {
                val localUri = ToneStorageHelper.copyToneToAppStorage(context, uri, "notif_tone")
                repo.preferences.setCustomNotificationTone((localUri ?: uri).toString(), finalTitle)
            }
        }
    }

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

    val alarmAudioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val finalTitle = resolveAudioDisplayName(uri, "Custom Alarm Audio")
            scope.launch {
                val localUri = ToneStorageHelper.copyToneToAppStorage(context, uri, "alarm_tone")
                repo.preferences.setCustomAlarmTone((localUri ?: uri).toString(), finalTitle)
            }
        }
    }

    var hasUsageAccess by remember { mutableStateOf<Boolean?>(null) }
    var hasPhonePermission by remember { mutableStateOf<Boolean?>(null) }
    var hasNotificationPermission by remember { mutableStateOf<Boolean?>(null) }
    var canScheduleExactAlarms by remember { mutableStateOf<Boolean?>(null) }
    var canUseFullScreenIntent by remember { mutableStateOf<Boolean?>(null) }
    var isNotificationMuted by remember { mutableStateOf(false) }

    suspend fun refreshPermissionsAsync() {
        val results = withContext(Dispatchers.IO) {
            listOf(
                PermissionUtils.hasUsageAccess(context),
                PermissionUtils.hasPhonePermission(context),
                PermissionUtils.hasNotificationPermission(context),
                PermissionUtils.canScheduleExactAlarms(context),
                PermissionUtils.canUseFullScreenIntent(context),
                com.theadditya.hanky.service.AlarmSoundController.isNotificationAudioMuted(context)
            )
        }
        hasUsageAccess = results[0]
        hasPhonePermission = results[1]
        hasNotificationPermission = results[2]
        canScheduleExactAlarms = results[3]
        canUseFullScreenIntent = results[4]
        isNotificationMuted = results[5]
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
    var rescanTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        refreshPermissionsAsync()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { refreshPermissionsAsync() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(rescanTrigger) {
        val shouldScan = rescanTrigger > 0 || withContext(Dispatchers.IO) { repo.getAppCount() == 0 }
        if (!shouldScan) return@LaunchedEffect
        isLoadingApps = true
        try {
            withContext(Dispatchers.IO) {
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
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isLoadingApps = false
        }
    }

    val missingPermissionsCount = listOfNotNull(
        hasUsageAccess?.takeIf { !it },
        hasPhonePermission?.takeIf { !it },
        hasNotificationPermission?.takeIf { !it },
        canScheduleExactAlarms?.takeIf { !it },
        canUseFullScreenIntent?.takeIf { !it }
    ).size

    val blockedCount = remember(blockedApps) { blockedApps.count { it.isBlocked } }
    val sleepSubtitle = remember(bedtimeHour, bedtimeMinute, wakeHour, wakeMinute, bedtimeAlarmEnabled) {
        val bedStr = ActiveHoursCalculator.formatTime(bedtimeHour, bedtimeMinute)
        val wakeStr = ActiveHoursCalculator.formatTime(wakeHour, wakeMinute)
        val alarmLabel = if (bedtimeAlarmEnabled) "Alarm on" else "Alarm off"
        "$bedStr – $wakeStr · $alarmLabel"
    }
    val remindersSubtitle = remember(inactivityReminderEnabled, inactivityIntervalMinutes, customNotificationTitle) {
        if (!inactivityReminderEnabled) "Paused"
        else {
            val intervalText = if (inactivityIntervalMinutes >= 120) "2h" else "${inactivityIntervalMinutes}m"
            "Every $intervalText · $customNotificationTitle"
        }
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hankyAmbientBackground(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = navBottomInset + 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_header") {
            Column {
                Text(
                    text = "Settings",
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    letterSpacing = (-0.4).sp,
                    color = TextPrimary
                )
                Text(
                    text = "Distractions, schedule, and look",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Single consolidated setup checklist banner (disappears when everything is enabled)
        if (missingPermissionsCount > 0) {
            item(key = "permissions_banner") {
                HankyCard(
                    containerColor = AccentOrange.copy(alpha = 0.08f),
                    borderColor = AccentOrange.copy(alpha = 0.35f),
                    cornerRadius = 16.dp,
                    onClick = { showPermissionsSheet = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HankySettingRow(
                        icon = Icons.Default.Security,
                        iconTint = HankyIconTint,
                        title = "Setup needed ($missingPermissionsCount)",
                        subtitle = "Tap to grant remaining system permissions",
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AccentOrange.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("Fix", color = AccentOrange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
            }
        }

        // Group 1: Focus & Distractions
        item(key = "focus_group") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HankySectionHeader(title = "Focus & Distractions")
                HankyCard(cornerRadius = 16.dp) {
                    HankySettingRow(
                        icon = Icons.Default.Block,
                        iconTint = HankyIconTint,
                        title = "Blocked Apps",
                        subtitle = if (blockedCount == 0) "No apps blocked yet" else "$blockedCount app${if (blockedCount == 1) "" else "s"} penalized during focus",
                        onClick = { showBlockedAppsSheet = true }
                    )
                }
            }
        }

        // Group 2: Schedule & Reminders
        item(key = "schedule_group") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HankySectionHeader(title = "Schedule & Reminders")
                HankyCard(cornerRadius = 16.dp) {
                    HankySettingRow(
                        icon = Icons.Default.Bedtime,
                        iconTint = HankyIconTint,
                        title = "Sleep & Morning Alarm",
                        subtitle = sleepSubtitle,
                        onClick = { showSleepSheet = true }
                    )
                    HorizontalDivider(color = DividerColor)
                    HankySettingRow(
                        icon = Icons.Default.NotificationsActive,
                        iconTint = HankyIconTint,
                        title = "Reminders & Chimes",
                        subtitle = remindersSubtitle,
                        onClick = { showRemindersSheet = true }
                    )
                }
            }
        }

        // Group 3: Appearance (1-tap live switching)
        item(key = "appearance_group") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HankySectionHeader(title = "Appearance")
                ThemeAndPaletteSelectorCard()
            }
        }
    }

    if (showPermissionsSheet) {
        PermissionsBottomSheet(
            hasUsageAccess = hasUsageAccess ?: true,
            hasPhonePermission = hasPhonePermission ?: true,
            hasNotificationPermission = hasNotificationPermission ?: true,
            canScheduleExactAlarms = canScheduleExactAlarms ?: true,
            canUseFullScreenIntent = canUseFullScreenIntent ?: true,
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    PermissionUtils.openAppNotificationSettings(context)
                }
            },
            onOpenUsageAccess = {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            },
            onOpenAppSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            onOpenExactAlarmSettings = {
                PermissionUtils.openExactAlarmSettings(context)
            },
            onOpenFullScreenIntentSettings = {
                PermissionUtils.openFullScreenIntentSettings(context)
            },
            onDismiss = { showPermissionsSheet = false }
        )
    }

    if (showBlockedAppsSheet) {
        BlockedAppsBottomSheet(
            blockedApps = blockedApps,
            isLoadingApps = isLoadingApps,
            onRescan = { rescanTrigger += 1 },
            onToggleApp = { pkg, isChecked ->
                scope.launch { repo.updateDistractionApp(pkg, isChecked) }
            },
            onAddCustomApp = { pkg, name ->
                scope.launch { repo.addCustomDistractionApp(pkg, name) }
            },
            onDismiss = { showBlockedAppsSheet = false }
        )
    }

    if (showSleepSheet) {
        SleepScheduleBottomSheet(
            context = context,
            repo = repo,
            bedtimeHour = bedtimeHour,
            bedtimeMinute = bedtimeMinute,
            wakeHour = wakeHour,
            wakeMinute = wakeMinute,
            bedtimeAlarmEnabled = bedtimeAlarmEnabled,
            canUseFullScreenIntent = canUseFullScreenIntent ?: true,
            canScheduleExactAlarms = canScheduleExactAlarms ?: true,
            customAlarmUri = customAlarmUri,
            customAlarmTitle = customAlarmTitle,
            isTestingWakeAlarm = isTestingWakeAlarm,
            onPickSystemAlarm = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_ALARM_ALERT_URI)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Morning Alarm Tone")
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    if (!customAlarmUri.isNullOrBlank()) {
                        val parsed = runCatching { Uri.parse(customAlarmUri) }.getOrNull()
                        if (parsed != null && parsed.scheme != android.content.ContentResolver.SCHEME_FILE) {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, parsed)
                        }
                    }
                }
                alarmTonePickerLauncher.launch(intent)
            },
            onPickCustomAlarmFile = {
                alarmAudioFilePickerLauncher.launch(arrayOf("audio/*"))
            },
            onDismiss = { showSleepSheet = false }
        )
    }

    if (showRemindersSheet) {
        RemindersBottomSheet(
            context = context,
            repo = repo,
            inactivityReminderEnabled = inactivityReminderEnabled,
            inactivityIntervalMinutes = inactivityIntervalMinutes,
            isNotificationMuted = isNotificationMuted,
            onRefreshMutedState = {
                val muted = com.theadditya.hanky.service.AlarmSoundController.isNotificationAudioMuted(context)
                isNotificationMuted = muted
                muted
            },
            customNotificationUri = customNotificationUri,
            customNotificationTitle = customNotificationTitle,
            isTestingNotifTone = isTestingNotifTone,
            onPickSystemNotifTone = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_NOTIFICATION_URI)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Notification Tone")
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    if (!customNotificationUri.isNullOrBlank()) {
                        val parsed = runCatching { Uri.parse(customNotificationUri) }.getOrNull()
                        if (parsed != null && parsed.scheme != android.content.ContentResolver.SCHEME_FILE) {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, parsed)
                        }
                    }
                }
                notificationTonePickerLauncher.launch(intent)
            },
            onPickCustomNotifFile = {
                notificationAudioFilePickerLauncher.launch(arrayOf("audio/*"))
            },
            onDismiss = { showRemindersSheet = false }
        )
    }
}
