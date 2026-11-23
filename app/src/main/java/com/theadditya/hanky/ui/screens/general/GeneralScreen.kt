package com.theadditya.hanky.ui.screens.general

import androidx.compose.foundation.BorderStroke
import com.theadditya.hanky.ui.components.neoBrutalBox
import com.theadditya.hanky.ui.components.neoBrutalShadow

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.theadditya.hanky.util.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GeneralScreen() {
    val context = LocalContext.current
    val repo = HankyApplication.instance.repository
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val sleepHours by repo.preferences.sleepHours.collectAsState(initial = 8)
    val blockedApps by repo.getAllDistractionApps().collectAsState(initial = emptyList())
    val customAlarmUri by repo.preferences.customAlarmUri.collectAsState(initial = null)
    val customAlarmTitle by repo.preferences.customAlarmTitle.collectAsState(initial = "Default System Alarm")

    var isTestingRingtone by remember { mutableStateOf(false) }

    // System Ringtone Picker Launcher
    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                val title = try {
                    RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: "Custom System Tone"
                } catch (e: Exception) {
                    "Custom System Tone"
                }
                scope.launch {
                    repo.preferences.setCustomAlarmTone(uri.toString(), title)
                }
            }
        }
    }

    // Custom Audio File Picker Launcher (MP3 / WAV / AAC)
    val audioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (ignored: Exception) {}

            var displayName: String? = null
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIndex >= 0) {
                        displayName = cursor.getString(nameIndex)
                    }
                }
            } catch (ignored: Exception) {}

            val finalTitle = displayName ?: "Custom Audio File"
            scope.launch {
                repo.preferences.setCustomAlarmTone(uri.toString(), finalTitle)
            }
        }
    }

    // Initialize directly with synchronous real system permission check to eliminate banner flash
    var hasUsageAccess by remember { mutableStateOf(PermissionUtils.hasUsageAccess(context)) }
    var hasPhonePermission by remember { mutableStateOf(PermissionUtils.hasPhonePermission(context)) }
    var isLoadingApps by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOnlyBlocked by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    // Re-verify Usage Access & Phone Permission dynamically on resume when returning from settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = PermissionUtils.hasUsageAccess(context)
                hasPhonePermission = PermissionUtils.hasPhonePermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Load installed launcher apps and known distraction apps
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            isLoadingApps = true
            try {
                val pm = context.packageManager

                // 1. Query launcher intent activities (apps visible in app drawer / launcher)
                val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val launcherApps = pm.queryIntentActivities(launcherIntent, 0)
                val launcherPackages = launcherApps.mapNotNull { it.activityInfo?.packageName }.toSet()

                // 2. Query non-system installed applications
                val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                val nonSystemPackages = installedApps.filter {
                    (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                }.map { it.packageName }.toSet()

                // 3. Known common distraction packages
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

        // 4. Appearance: Theme Mode & Color Palette
        item {
            com.theadditya.hanky.ui.components.ThemeAndPaletteSelectorCard()
        }

        // 5. Sleep Schedule Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, NeoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, tint = AccentBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Sleep Schedule",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 15.sp
                            )
                        }
                        Text(
                            "$sleepHours hrs",
                            fontWeight = FontWeight.Bold,
                            color = AccentBlue,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Slider(
                        value = sleepHours.toFloat(),
                        onValueChange = { scope.launch { repo.preferences.updateSleepHours(it.toInt()) } },
                        valueRange = 4f..12f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentBlue,
                            activeTrackColor = AccentBlue
                        )
                    )
                }
            }
        }

        // 6. Inactivity Alert & Custom Alarm Tone Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, NeoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AccentOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Inactivity Alarm Tone",
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 15.sp
                                )
                                Text(
                                    "Chimes hourly if you are idle during waking hours",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    // Active Tone Box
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
                                    text = "ACTIVE ALARM TONE",
                                    color = AccentOrange,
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

                        // Preview / Stop Button
                        FilledTonalButton(
                            onClick = {
                                if (isTestingRingtone) {
                                    com.theadditya.hanky.service.InactivityReceiver.stopActiveRingtone()
                                    isTestingRingtone = false
                                } else {
                                    isTestingRingtone = true
                                    com.theadditya.hanky.service.InactivityReminderManager.triggerTestChime(context)
                                    scope.launch {
                                        kotlinx.coroutines.delay(6500)
                                        isTestingRingtone = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isTestingRingtone) AccentRed else AccentOrange.copy(alpha = 0.15f),
                                contentColor = if (isTestingRingtone) androidx.compose.ui.graphics.Color.White else AccentOrange
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                if (isTestingRingtone) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isTestingRingtone) "Stop" else "Test",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Action Buttons Row: System Tones & Audio File
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(
                                        RingtoneManager.EXTRA_RINGTONE_TYPE,
                                        RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE
                                    )
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Hanky Alarm Tone")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    if (!customAlarmUri.isNullOrBlank()) {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(customAlarmUri))
                                    }
                                }
                                ringtonePickerLauncher.launch(intent)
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
                            onClick = {
                                audioFilePickerLauncher.launch("audio/*")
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
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentGreen)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Audio File", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    // Reset to Default option (if custom tone is set)
                    if (customAlarmUri != null) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    repo.preferences.setCustomAlarmTone(null, null)
                                }
                            },
                            modifier = Modifier.align(Alignment.End),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset to Default Alarm", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // 7. Blocked Apps Section Header, Search & Dedicated Scrollable Box
        item {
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
                    TextButton(
                        onClick = { showAddCustomDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = AccentOrange)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                        label = { Text("Blocked (${blockedApps.count { it.isBlocked }})", fontSize = 12.sp) },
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
}
