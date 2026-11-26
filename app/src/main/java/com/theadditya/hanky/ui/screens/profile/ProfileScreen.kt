package com.theadditya.hanky.ui.screens.profile

import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.model.DailyRecordEntity
import com.theadditya.hanky.data.model.UserEntity
import com.theadditya.hanky.ui.components.AccountSettingsDialog
import com.theadditya.hanky.ui.components.ChangePasswordDialog
import com.theadditya.hanky.ui.components.HankyThemedLogo
import com.theadditya.hanky.ui.components.TermsAndPolicyDialog
import com.theadditya.hanky.ui.components.neoBrutalShadow
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class DayFocusStat(
    val date: LocalDate,
    val dayLabel: String,
    val dateLabel: String,
    val elapsedMinutes: Int,
    val targetMinutes: Int,
    val isToday: Boolean,
    val isGoalAchieved: Boolean
)

@Composable
fun ProfileScreen() {
    val context = LocalContext.current
    val repo = HankyApplication.instance.repository
    val scope = rememberCoroutineScope()

    val activeUser by repo.activeUserFlow.collectAsState(initial = repo.cachedUser)
    val cachedAvatarUri by repo.preferences.profilePictureUriState.collectAsState()
    val effectiveAvatarUri = activeUser?.profilePictureUri ?: cachedAvatarUri

    val currentStreak by repo.preferences.currentStreak.collectAsState(initial = 0)
    val userNamePreference by repo.preferences.userName.collectAsState(initial = repo.preferences.cachedUserName)
    val userBioPreference by repo.preferences.userBio.collectAsState(initial = repo.preferences.cachedUserBio)
    val dailyRecords by repo.getAllDailyRecords().collectAsState(initial = emptyList())
    val todayTasks by repo.getTodayActivities().collectAsState(initial = emptyList())

    val recordMap = remember(dailyRecords) {
        dailyRecords.associateBy { it.date }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val displayName = activeUser?.username ?: userNamePreference
    val displayBio = activeUser?.bio ?: userBioPreference

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        item(key = "profile_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Profile & Identity",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = TextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showEditProfileDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = AccentOrange)
                    }
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings & Account",
                            tint = AccentOrange
                        )
                    }
                }
            }
        }

        // Profile Identity Card
        item(key = "profile_identity") {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, NeoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .neoBrutalShadow(
                        shadowColor = NeoShadow,
                        offsetX = 3.dp,
                        offsetY = 3.dp,
                        cornerRadius = 20.dp
                    )
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Profile Avatar with edit shortcut
                    Box(contentAlignment = Alignment.BottomEnd) {
                        UserAvatarView(
                            pictureUri = effectiveAvatarUri,
                            size = 68.dp
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AccentOrange)
                                .border(BorderStroke(1.5.dp, NeoBorder), CircleShape)
                                .clickable { showEditProfileDialog = true }
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = "Change Picture",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@$displayName",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 18.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Pronouns & Age Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CardBackground)
                                    .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = activeUser?.pronouns ?: "They/Them",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CardBackground)
                                    .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${activeUser?.age ?: 21} yrs",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = displayBio,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
            }
        }

        // Accountability & Purpose Details Card
        item(key = "profile_credentials") {
            Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, NeoBorder),
            modifier = Modifier
                .fillMaxWidth()
                .neoBrutalShadow(
                    shadowColor = NeoShadow,
                    offsetX = 3.dp,
                    offsetY = 3.dp,
                    cornerRadius = 18.dp
                )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Accountability Credentials & Focus Purpose",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Email Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Email, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Email: ", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = activeUser?.email ?: "focusmaster@hanky.app",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Primary Goal Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TrackChanges, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Focus Domain: ", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = activeUser?.primaryGoal ?: "Deep Work & Coding",
                        color = AccentGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Daily Target Hours
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Daily Target Commitment: ", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = "%.1f hrs / day".format(activeUser?.dailyTargetHours ?: 6.0f),
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Accountability Partner
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Accountability Partner: ", color = TextSecondary, fontSize = 12.sp)
                    val partner = activeUser?.accountabilityPartnerEmail
                    Text(
                        text = if (!partner.isNullOrBlank()) partner else "None (Self-Accountable)",
                        color = if (!partner.isNullOrBlank()) TextPrimary else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                HorizontalDivider(color = DividerColor, modifier = Modifier.padding(vertical = 10.dp))

                // Settings & Security Shortcut Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(NeoInset)
                        .border(BorderStroke(1.dp, NeoBorder), RoundedCornerShape(10.dp))
                        .clickable { showSettingsDialog = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Security, Policies & App Settings",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                }
            }
        }
        }

        // Stats Row (Current Streak & History)
        item(key = "profile_stats") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Current Streak
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, NeoBorder),
                modifier = Modifier
                    .weight(1f)
                    .neoBrutalShadow(
                        shadowColor = NeoShadow,
                        offsetX = 3.dp,
                        offsetY = 3.dp,
                        cornerRadius = 16.dp
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = AccentOrange)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$currentStreak Days", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 18.sp)
                    Text("Current Streak", color = TextSecondary, fontSize = 12.sp)
                }
            }

            // Total Logged Days (isolated pulse animation)
            TotalLoggedDaysStatCard(
                totalDays = dailyRecords.size,
                modifier = Modifier.weight(1f)
            )
        }
        }

        // Focus & Improvement Graph
        item(key = "profile_chart") {
            FocusImprovementChart(
                dailyRecords = dailyRecords,
                todayTasks = todayTasks
            )
        }

        // Monthly Consistency Heatmap (1 Month Calendar with Dates)
        item(key = "profile_calendar") {
            MonthlyConsistencyCalendar(
                dailyRecords = dailyRecords,
                todayTasks = todayTasks
            )
        }

        item(key = "profile_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Edit Profile Customization Dialog
    if (showEditProfileDialog) {
        EditProfileDialog(
            activeUser = activeUser,
            defaultName = displayName,
            defaultBio = displayBio,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updatedUser ->
                scope.launch {
                    repo.updateUserProfile(updatedUser)
                    showEditProfileDialog = false
                }
            }
        )
    }

    // Comprehensive Settings & Preferences Dialog
    if (showSettingsDialog) {
        AccountSettingsDialog(
            activeUser = activeUser,
            onDismiss = { showSettingsDialog = false },
            onChangePassword = {
                showSettingsDialog = false
                showChangePasswordDialog = true
            },
            onViewTerms = {
                showTermsDialog = true
            },
            onSignOut = {
                showSettingsDialog = false
                showSignOutDialog = true
            }
        )
    }

    // Change Password Dialog
    if (showChangePasswordDialog && activeUser != null) {
        ChangePasswordDialog(
            userId = activeUser!!.id,
            onDismiss = { showChangePasswordDialog = false },
            onSuccess = {
                showChangePasswordDialog = false
                android.widget.Toast.makeText(context, "Password changed successfully.", android.widget.Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Terms & Accountability Policy Dialog
    if (showTermsDialog) {
        TermsAndPolicyDialog(
            onDismiss = { showTermsDialog = false }
        )
    }

    // Sign Out Confirmation Dialog
    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = SurfaceDark,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AccentRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out of Hanky?", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = "Your tasks, streak history, and preferences are safely preserved on your device.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repo.logout()
                            showSignOutDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TotalLoggedDaysStatCard(
    totalDays: Int,
    modifier: Modifier = Modifier
) {
    val starPulseTransition = rememberInfiniteTransition(label = "starPulse")
    val starScale by starPulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starScale"
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, NeoBorder),
        modifier = modifier.neoBrutalShadow(
            shadowColor = NeoShadow,
            offsetX = 3.dp,
            offsetY = 3.dp,
            cornerRadius = 16.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                tint = AccentGreen,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = starScale
                        scaleY = starScale
                    }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("$totalDays Days", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 18.sp)
            Text("Total History", color = TextSecondary, fontSize = 12.sp)
        }
    }
}

/**
 * Avatar View supporting custom gallery photo (URI) decoded asynchronously on IO with downsampling.
 */
@Composable
fun UserAvatarView(
    pictureUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, pictureUri) {
        value = if (!pictureUri.isNullOrBlank() && (pictureUri.startsWith("content://") || pictureUri.startsWith("file://"))) {
            withContext(Dispatchers.IO) {
                try {
                    val uri = Uri.parse(pictureUri)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            val maxDim = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
                            if (maxDim > 256) {
                                val scale = 256f / maxDim.toFloat()
                                decoder.setTargetSize(
                                    (info.size.width * scale).toInt().coerceAtLeast(1),
                                    (info.size.height * scale).toInt().coerceAtLeast(1)
                                )
                            }
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            android.graphics.BitmapFactory.decodeStream(stream)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
        } else null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(CardBackground)
            .border(BorderStroke(2.dp, NeoBorder), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val decodedBitmap = bitmap
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = "Profile Picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (pictureUri == "avatar_hanky" || pictureUri == null) {
            // Default Theme-Reactive Hanky Logo (balanced & centered inside avatar ring)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardBackground),
                contentAlignment = Alignment.Center
            ) {
                HankyThemedLogo(
                    contentDescription = "Hanky Avatar",
                    modifier = Modifier.fillMaxSize(0.56f)
                )
            }
        } else {
            val (icon, tint, bg) = when (pictureUri) {
                "avatar_fire" -> Triple(Icons.Default.LocalFireDepartment, Color.White, AccentOrange)
                "avatar_bolt" -> Triple(Icons.Default.Bolt, Color.White, AccentBlue)
                "avatar_shield" -> Triple(Icons.Default.Shield, Color.White, Color(0xFF8854D0))
                "avatar_brain" -> Triple(Icons.Default.Psychology, Color.White, AccentGreen)
                "avatar_star" -> Triple(Icons.Default.Star, Color.White, Color(0xFFE67E22))
                "avatar_target" -> Triple(Icons.Default.GpsFixed, Color.White, AccentRed)
                else -> Triple(Icons.Default.Person, Color.White, AccentOrange)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

/**
 * Full Edit Profile Dialog with Avatar Selector, Username, Pronouns, Age, Bio, Goal, and Partner.
 */
@Composable
fun EditProfileDialog(
    activeUser: UserEntity?,
    defaultName: String,
    defaultBio: String,
    onDismiss: () -> Unit,
    onSave: (UserEntity) -> Unit
) {
    val context = LocalContext.current

    val cachedAvatar = HankyApplication.instance.preferencesManager.cachedProfilePictureUri
    var selectedPictureUri by remember { mutableStateOf(activeUser?.profilePictureUri ?: cachedAvatar) }
    var username by remember { mutableStateOf(activeUser?.username ?: defaultName) }
    var pronouns by remember { mutableStateOf(activeUser?.pronouns ?: "They/Them") }
    var ageText by remember { mutableStateOf((activeUser?.age ?: 21).toString()) }
    var bio by remember { mutableStateOf(activeUser?.bio ?: defaultBio) }
    var primaryGoal by remember { mutableStateOf(activeUser?.primaryGoal ?: "Deep Work & Coding") }
    var dailyTargetHours by remember { mutableFloatStateOf(activeUser?.dailyTargetHours ?: 6.0f) }
    var accountabilityPartnerEmail by remember { mutableStateOf(activeUser?.accountabilityPartnerEmail ?: "") }

    var validationError by remember { mutableStateOf<String?>(null) }

    // Modern photo picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPictureUri = uri.toString()
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (ignored: Exception) {}
        }
    }

    val presetAvatars = listOf(
        Pair("avatar_hanky", "Hanky 3D"),
        Pair("avatar_fire", "Fire"),
        Pair("avatar_bolt", "Energy"),
        Pair("avatar_shield", "Shield"),
        Pair("avatar_brain", "Focus"),
        Pair("avatar_star", "Legend"),
        Pair("avatar_target", "Target")
    )
    val pronounOptions = listOf("He/Him", "She/Her", "They/Them", "Ze/Zir", "Other")
    val goalOptions = listOf(
        "Deep Work & Coding",
        "Academics & Study",
        "Fitness & Health",
        "Startup & Business",
        "Creative & Writing"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = AccentOrange)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Customize Profile", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = AccentRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Profile Picture / Avatar Selector
                Text("Profile Picture / Avatar", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarView(pictureUri = selectedPictureUri, size = 52.dp)
                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = CardBackground),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentOrange)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo", color = TextPrimary, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Or choose focus avatar preset:", color = TextSecondary, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(6.dp))

                // Preset Avatars Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetAvatars.forEach { (avatarKey, _) ->
                        val isSelected = selectedPictureUri == avatarKey
                        Box(
                            modifier = Modifier
                                .clickable { selectedPictureUri = avatarKey }
                                .then(
                                    if (isSelected) Modifier.border(2.dp, AccentOrange, CircleShape)
                                    else Modifier
                                )
                                .padding(2.dp)
                        ) {
                            UserAvatarView(pictureUri = avatarKey, size = 36.dp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Username
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        validationError = null
                    },
                    label = { Text("Username (@unique)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Pronouns & Age Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentOrange,
                            unfocusedBorderColor = CardBackground
                        ),
                        modifier = Modifier.weight(0.35f)
                    )

                    Column(modifier = Modifier.weight(0.65f)) {
                        Text("Pronouns", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            pronounOptions.forEach { pronoun ->
                                val isSelected = pronouns == pronoun
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AccentOrange else CardBackground)
                                        .clickable { pronouns = pronoun }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = pronoun,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else TextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Motto / Bio
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Motto / Bio") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Primary Goal Selection
                Text("Primary Focus Domain", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    goalOptions.forEach { goal ->
                        val isSelected = primaryGoal == goal
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) AccentBlue else CardBackground)
                                .clickable { primaryGoal = goal }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = goal,
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White else TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Daily Target Hours Slider
                Text(
                    text = "Daily Target Commitment: %.1f hrs".format(dailyTargetHours),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = dailyTargetHours,
                    onValueChange = { dailyTargetHours = it },
                    valueRange = 2f..14f,
                    steps = 11,
                    colors = SliderDefaults.colors(thumbColor = AccentOrange, activeTrackColor = AccentOrange)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Accountability Partner Email
                OutlinedTextField(
                    value = accountabilityPartnerEmail,
                    onValueChange = { accountabilityPartnerEmail = it },
                    label = { Text("Accountability Partner Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUsername = username.trim()
                    if (cleanUsername.length < 3) {
                        validationError = "Username must be at least 3 characters"
                        return@Button
                    }
                    val ageInt = ageText.toIntOrNull() ?: 21

                    val base = activeUser ?: UserEntity(
                        email = "focusmaster@hanky.app",
                        username = cleanUsername,
                        passwordHash = ""
                    )

                    val updated = base.copy(
                        username = cleanUsername,
                        profilePictureUri = selectedPictureUri,
                        pronouns = pronouns,
                        age = ageInt,
                        bio = bio.trim(),
                        primaryGoal = primaryGoal,
                        dailyTargetHours = dailyTargetHours,
                        accountabilityPartnerEmail = accountabilityPartnerEmail.trim()
                    )

                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
            ) {
                Text("Save Profile", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun FocusImprovementChart(
    dailyRecords: List<DailyRecordEntity>,
    todayTasks: List<ActivityEntity>
) {
    var selectedRangeIndex by remember { mutableStateOf(0) } // 0 -> 7 Days, 1 -> 14 Days
    val daysCount = if (selectedRangeIndex == 0) 7 else 14
    val today = LocalDate.now()

    val recordMap = remember(dailyRecords) {
        dailyRecords.associateBy { it.date }
    }

    val dayStats = remember(daysCount, dailyRecords, todayTasks) {
        (0 until daysCount).reversed().map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val dateStr = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            val isToday = daysAgo == 0

            val (elapsedSec, targetSec) = if (isToday) {
                val elapsed = todayTasks.sumOf { it.elapsedSeconds }
                val target = todayTasks.sumOf { it.totalRequiredSeconds }
                Pair(elapsed, target)
            } else {
                val record = recordMap[dateStr]
                Pair(record?.totalElapsedSeconds ?: 0L, record?.totalTargetSeconds ?: 0L)
            }

            val elapsedMin = (elapsedSec / 60).toInt()
            val targetMin = (targetSec / 60).toInt()
            val isGoalAchieved = if (targetSec > 0) {
                (elapsedSec.toDouble() / targetSec.toDouble()) >= 0.8
            } else elapsedSec > 0

            DayFocusStat(
                date = date,
                dayLabel = date.dayOfWeek.name.take(3),
                dateLabel = date.dayOfMonth.toString(),
                elapsedMinutes = elapsedMin,
                targetMinutes = targetMin,
                isToday = isToday,
                isGoalAchieved = isGoalAchieved
            )
        }
    }

    val totalMinutes = dayStats.sumOf { it.elapsedMinutes }
    val avgMinutesPerDay = totalMinutes / daysCount
    val maxMinutes = (dayStats.maxOfOrNull { it.elapsedMinutes } ?: 60).coerceAtLeast(60)

    // Calculate growth/improvement: compare recent half with earlier half
    val halfPoint = daysCount / 2
    val earlierHalf = dayStats.take(halfPoint)
    val recentHalf = dayStats.takeLast(daysCount - halfPoint)
    val earlierAvg = earlierHalf.map { it.elapsedMinutes }.average().let { if (it.isNaN()) 0.0 else it }
    val recentAvg = recentHalf.map { it.elapsedMinutes }.average().let { if (it.isNaN()) 0.0 else it }

    val growthPercentage = when {
        earlierAvg > 0 -> (((recentAvg - earlierAvg) / earlierAvg) * 100).toInt()
        recentAvg > 0 -> 100
        else -> 0
    }

    val bestDay = dayStats.maxByOrNull { it.elapsedMinutes }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, NeoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .neoBrutalShadow(
                shadowColor = NeoShadow,
                offsetX = 3.dp,
                offsetY = 3.dp,
                cornerRadius = 20.dp
            )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header Row: Title & Range Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Focus & Improvement",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                }

                // Range Toggle Chips (7D vs 14D)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("7D", "14D").forEachIndexed { index, label ->
                        val isSelected = selectedRangeIndex == index
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) AccentOrange else NeoInset,
                            animationSpec = tween(200),
                            label = "rangeChipBg"
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(chipBg)
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (isSelected) AccentOrange else NeoBorder
                                    ),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedRangeIndex = index }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Summary Metrics Grid (Total Hours, Daily Average, Trend)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardBackground.copy(alpha = 0.5f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Metric 1: Total Focus Time
                Column {
                    Text("Total Focus", color = TextSecondary, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    val hours = totalMinutes / 60
                    val mins = totalMinutes % 60
                    Text(
                        text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 15.sp
                    )
                }

                // Metric 2: Daily Average
                Column {
                    Text("Daily Average", color = TextSecondary, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    val avgHrs = avgMinutesPerDay / 60
                    val avgMins = avgMinutesPerDay % 60
                    Text(
                        text = if (avgHrs > 0) "${avgHrs}h ${avgMins}m" else "${avgMins}m",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 15.sp
                    )
                }

                // Metric 3: Improvement Trend
                Column {
                    Text("Improvement", color = TextSecondary, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (growthPercentage > 0) {
                            Icon(
                                Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = AccentGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "+$growthPercentage%",
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen,
                                fontSize = 15.sp
                            )
                        } else if (growthPercentage < 0) {
                            Icon(
                                Icons.AutoMirrored.Filled.TrendingDown,
                                contentDescription = null,
                                tint = AccentRed,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "$growthPercentage%",
                                fontWeight = FontWeight.Bold,
                                color = AccentRed,
                                fontSize = 15.sp
                            )
                        } else {
                            Text(
                                text = "Steady",
                                fontWeight = FontWeight.Bold,
                                color = AccentBlue,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // The Visual Bar Graph
            val chartHeight = 110.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight + 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                dayStats.forEach { stat ->
                    val fraction = (stat.elapsedMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                    val barHeight = (fraction * chartHeight.value).dp.coerceAtLeast(6.dp)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        // Value label on top
                        if (stat.elapsedMinutes > 0) {
                            val labelText = if (stat.elapsedMinutes >= 60) {
                                "%.1fh".format(stat.elapsedMinutes / 60f)
                            } else {
                                "${stat.elapsedMinutes}m"
                            }
                            Text(
                                text = labelText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (stat.isGoalAchieved) AccentGreen else AccentOrange,
                                maxLines = 1
                            )
                        } else {
                            Text(text = "·", fontSize = 9.sp, color = TextSecondary)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Vertical Bar
                        val barBrush = when {
                            stat.elapsedMinutes == 0 -> Brush.linearGradient(listOf(CardBackground, CardBackground))
                            stat.isGoalAchieved -> Brush.verticalGradient(listOf(AccentGreen, AccentGreen.copy(alpha = 0.5f)))
                            else -> Brush.verticalGradient(listOf(AccentOrange, AccentOrange.copy(alpha = 0.5f)))
                        }

                        val barModifier = Modifier
                            .width(if (daysCount == 7) 20.dp else 11.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barBrush)
                            .let { mod ->
                                if (stat.isToday) mod.border(1.5.dp, AccentOrange, RoundedCornerShape(6.dp))
                                else mod
                            }

                        Box(modifier = barModifier)

                        Spacer(modifier = Modifier.height(6.dp))

                        // Day of week label
                        Text(
                            text = stat.dayLabel,
                            fontSize = 10.sp,
                            fontWeight = if (stat.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (stat.isToday) AccentOrange else TextSecondary,
                            maxLines = 1
                        )

                        // Date day of month
                        Text(
                            text = stat.dateLabel,
                            fontSize = 9.sp,
                            color = if (stat.isToday) AccentOrange else TextSecondary.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Highlight / Insight
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardBackground.copy(alpha = 0.4f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = AccentOrange,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (bestDay != null && bestDay.elapsedMinutes > 0) {
                    val bestHrs = bestDay.elapsedMinutes / 60
                    val bestMins = bestDay.elapsedMinutes % 60
                    Text(
                        text = "Peak focus day: ${bestDay.dayLabel} (${bestDay.dateLabel}) with ${if (bestHrs > 0) "${bestHrs}h ${bestMins}m" else "${bestMins}m"} completed!",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Text(
                        text = "Start and finish tasks today to build your improvement trajectory!",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyConsistencyCalendar(
    dailyRecords: List<DailyRecordEntity>,
    todayTasks: List<ActivityEntity>
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()

    val recordMap = remember(dailyRecords) {
        dailyRecords.associateBy { it.date }
    }

    val firstDayOfMonth = currentMonth.atDay(1)
    val daysInMonth = currentMonth.lengthOfMonth()
    val startDayOffset = firstDayOfMonth.dayOfWeek.value - 1 // 0 for Mon, 6 for Sun

    val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
    val dayNames = listOf("M", "T", "W", "T", "F", "S", "S")

    // Calculate month stats
    val (goalDaysCount, activeDaysCount) = remember(currentMonth, dailyRecords, todayTasks) {
        var goalCount = 0
        var activeCount = 0
        for (day in 1..daysInMonth) {
            val date = currentMonth.atDay(day)
            val dateStr = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            if (date.isEqual(today)) {
                val elapsed = todayTasks.sumOf { it.elapsedSeconds }
                val target = todayTasks.sumOf { it.totalRequiredSeconds }
                if (todayTasks.isNotEmpty() || elapsed > 0) {
                    activeCount++
                    if (target > 0 && (elapsed.toDouble() / target.toDouble()) >= 0.8) {
                        goalCount++
                    } else if (target == 0L && elapsed > 0) {
                        goalCount++
                    }
                }
            } else if (date.isBefore(today)) {
                val record = recordMap[dateStr]
                if (record != null && (record.activityCount > 0 || record.totalTargetSeconds > 0)) {
                    activeCount++
                    if (record.isStreakMaintained) {
                        goalCount++
                    }
                }
            }
        }
        Pair(goalCount, activeCount)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, NeoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .neoBrutalShadow(
                shadowColor = NeoShadow,
                offsetX = 3.dp,
                offsetY = 3.dp,
                cornerRadius = 20.dp
            )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Month Header with Prev/Next Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Consistency",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = currentMonth.format(monthFormatter),
                        color = AccentOrange,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { currentMonth = currentMonth.minusMonths(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous Month",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (currentMonth != YearMonth.now()) {
                        TextButton(
                            onClick = { currentMonth = YearMonth.now() },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("Current", color = AccentOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(
                        onClick = { currentMonth = currentMonth.plusMonths(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next Month",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Month Progress Stats Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardBackground.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Goals Hit: $goalDaysCount days",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = if (activeDaysCount > 0) "${((goalDaysCount.toDouble() / activeDaysCount.toDouble()) * 100).toInt()}% Success" else "No tasks logged",
                    color = if (goalDaysCount > 0) AccentGreen else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Day of Week Header Row (M T W T F S S)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayNames.forEach { dayName ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayName,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar Grid: calculate weeks (rows of 7)
            val totalSlots = startDayOffset + daysInMonth
            val totalWeeks = (totalSlots + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (weekIndex in 0 until totalWeeks) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (dayOfWeek in 0 until 7) {
                            val slotIndex = weekIndex * 7 + dayOfWeek
                            val dayNumber = slotIndex - startDayOffset + 1

                            if (dayNumber in 1..daysInMonth) {
                                val cellDate = currentMonth.atDay(dayNumber)
                                val dateStr = cellDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                                val isToday = cellDate.isEqual(today)
                                val isFuture = cellDate.isAfter(today)

                                val (isGoalAchieved, hasLoggedRecord) = when {
                                    isToday -> {
                                        val elapsed = todayTasks.sumOf { it.elapsedSeconds }
                                        val target = todayTasks.sumOf { it.totalRequiredSeconds }
                                        val achieved = if (target > 0) (elapsed.toDouble() / target.toDouble()) >= 0.8 else elapsed > 0
                                        Pair(achieved, todayTasks.isNotEmpty() || elapsed > 0)
                                    }
                                    isFuture -> Pair(false, false)
                                    else -> {
                                        val record = recordMap[dateStr]
                                        val achieved = record?.isStreakMaintained == true
                                        val hasRecord = record != null && (record.activityCount > 0 || record.totalTargetSeconds > 0)
                                        Pair(achieved, hasRecord)
                                    }
                                }

                                val (tileBg, tileBorder, textColor) = when {
                                    isGoalAchieved -> Triple(
                                        AccentGreen.copy(alpha = 0.22f),
                                        AccentGreen,
                                        AccentGreen
                                    )
                                    hasLoggedRecord -> Triple(
                                        AccentRed.copy(alpha = 0.22f),
                                        AccentRed,
                                        AccentRed
                                    )
                                    isFuture -> Triple(
                                        CardBackground.copy(alpha = 0.25f),
                                        Color.Transparent,
                                        TextSecondary.copy(alpha = 0.35f)
                                    )
                                    else -> Triple(
                                        CardBackground,
                                        Color.Transparent,
                                        TextSecondary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tileBg)
                                        .let { mod ->
                                            when {
                                                isToday -> mod.border(2.dp, AccentOrange, RoundedCornerShape(8.dp))
                                                tileBorder != Color.Transparent -> mod.border(1.dp, tileBorder, RoundedCornerShape(8.dp))
                                                else -> mod
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = dayNumber.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (isToday || isGoalAchieved || hasLoggedRecord) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isToday) AccentOrange else textColor
                                        )
                                        if (isGoalAchieved || isToday) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isToday) AccentOrange else AccentGreen)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Empty spacer for leading/trailing slots
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AccentGreen)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Goal (≥80%)", color = TextSecondary, fontSize = 10.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AccentRed)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Missed (<80%)", color = TextSecondary, fontSize = 10.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .border(1.5.dp, AccentOrange, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Today", color = TextSecondary, fontSize = 10.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(CardBackground)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("No tasks", color = TextSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}
