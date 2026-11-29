package com.theadditya.hanky.ui.screens.profile

import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.DailyRecordEntity
import com.theadditya.hanky.data.model.UserEntity
import com.theadditya.hanky.ui.components.AccountSettingsDialog
import com.theadditya.hanky.ui.components.BadgesGallerySheet
import com.theadditya.hanky.ui.components.ChangePasswordDialog
import com.theadditya.hanky.ui.components.HankyAlertDialog
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.ProfileBadgesPreviewCard
import com.theadditya.hanky.ui.components.HankyEaseOut
import com.theadditya.hanky.ui.components.HankyModalBottomSheet
import com.theadditya.hanky.ui.components.HankyPillChip
import com.theadditya.hanky.ui.components.HankySettingRow
import com.theadditya.hanky.ui.components.HankySheetHeader
import com.theadditya.hanky.ui.components.HankyThemeImageLogo
import com.theadditya.hanky.ui.components.TermsAndPolicyDialog
import com.theadditya.hanky.ui.components.build3DBevelBorderBrush
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.components.hankyInteractive
import com.theadditya.hanky.ui.components.hankyTextFieldColors
import com.theadditya.hanky.ui.components.resolve3DShadowColor
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val ISO_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
private val MONTH_YEAR_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
private val avatarBitmapCache = android.util.LruCache<String, android.graphics.Bitmap>(4)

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

    val currentStreak by repo.preferences.currentStreakState.collectAsState()
    val userNamePreference by repo.preferences.userName.collectAsState(initial = repo.preferences.cachedUserName)
    val userBioPreference by repo.preferences.userBio.collectAsState(initial = repo.preferences.cachedUserBio)
    val dailyRecords by repo.dailyRecordsState.collectAsState()
    val todayTasks by repo.todayActivitiesState.collectAsState()
    val badges by repo.badgesState.collectAsState()
    val weeklyImprovement by repo.weeklyImprovementState.collectAsState()
    val unseenBadgeCount by repo.unseenBadgeCountState.collectAsState()

    val recordMap = remember(dailyRecords) {
        dailyRecords.associateBy { it.date }
    }
    val todayElapsedSec = remember(todayTasks) { todayTasks.sumOf { it.elapsedSeconds } }
    val todayTargetSec = remember(todayTasks) { todayTasks.sumOf { it.totalRequiredSeconds } }
    val todayHasTasks = remember(todayTasks) { todayTasks.isNotEmpty() }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showBadgesSheet by remember { mutableStateOf(false) }
    var selectedBadgeIdForSheet by remember { mutableStateOf<String?>(null) }

    val displayName = activeUser?.username ?: userNamePreference
    val displayBio = activeUser?.bio ?: userBioPreference

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hankyAmbientBackground(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = navBottomInset + 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        item(key = "profile_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Profile",
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.4).sp,
                    color = TextPrimary
                )
                val hdrColors = LocalHankyColors.current
                val btnShape = RoundedCornerShape(9.dp)
                val btnShadow = resolve3DShadowColor(hdrColors)
                val accentShadow = AccentOrange.copy(alpha = if (hdrColors.isDark) 0.40f else 0.25f)
                val rimBrush = remember(hdrColors) { build3DBevelBorderBrush(hdrColors) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .shadow(
                                elevation = 3.dp,
                                shape = btnShape,
                                clip = false,
                                ambientColor = btnShadow,
                                spotColor = btnShadow
                            )
                            .hankyInteractive(
                                cornerRadius = 9.dp,
                                pressScale = 0.92f,
                                onClick = { showEditProfileDialog = true }
                            )
                            .background(SurfaceDark)
                            .border(BorderStroke(Card3DTokens.BorderWidth, rimBrush), btnShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Profile",
                            tint = HankyIconTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .shadow(
                                elevation = 3.dp,
                                shape = btnShape,
                                clip = false,
                                ambientColor = accentShadow,
                                spotColor = accentShadow
                            )
                            .hankyInteractive(
                                cornerRadius = 9.dp,
                                pressScale = 0.92f,
                                onClick = { showSettingsDialog = true }
                            )
                            .background(SurfaceDark)
                            .border(Card3DTokens.BorderWidth, AccentOrange.copy(alpha = 0.45f), btnShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Account Settings",
                            tint = HankyIconTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // Unified Hero Identity + 3-Stat Strip 3D Card
        item(key = "profile_hero") {
            val heroColors = LocalHankyColors.current
            val heroPrimaryWave = remember { Path() }
            val heroSecondaryWave = remember { Path() }
            val heroSheenBand = remember { Path() }
            HankyCard(
                cornerRadius = 18.dp,
                borderColor = heroColors.primary.copy(alpha = 0.42f),
                elevation = 9.dp,
                shadowTint = heroColors.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Subtle top brand crown bar distinguishing Hero from secondary cards
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(heroColors.brandGradient)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val w = size.width
                                val h = size.height

                                // Ambient diagonal corner gradient glow
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            heroColors.primary.copy(alpha = if (heroColors.isDark) 0.14f else 0.08f),
                                            heroColors.tertiary.copy(alpha = if (heroColors.isDark) 0.16f else 0.10f),
                                            Color.Transparent
                                        ),
                                        start = Offset(w, 0f),
                                        end = Offset(0f, h)
                                    )
                                )

                                // Wide architectural back wave sweeping across right half
                                heroSecondaryWave.reset()
                                heroSecondaryWave.moveTo(w * 0.12f, h)
                                heroSecondaryWave.cubicTo(
                                    w * 0.38f, h * 0.10f,
                                    w * 0.70f, h * 0.68f,
                                    w, h * 0.16f
                                )
                                heroSecondaryWave.lineTo(w, h)
                                heroSecondaryWave.close()
                                drawPath(
                                    path = heroSecondaryWave,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            heroColors.tertiary.copy(alpha = if (heroColors.isDark) 0.22f else 0.14f),
                                            heroColors.primary.copy(alpha = if (heroColors.isDark) 0.10f else 0.06f),
                                            Color.Transparent
                                        ),
                                        start = Offset(w, h * 0.16f),
                                        end = Offset(w * 0.12f, h)
                                    )
                                )

                                // Sculpted foreground wave with soft luminous sheen (no hard crossing line)
                                heroPrimaryWave.reset()
                                heroPrimaryWave.moveTo(w * 0.28f, h)
                                heroPrimaryWave.cubicTo(
                                    w * 0.52f, h * 0.34f,
                                    w * 0.78f, h * 0.84f,
                                    w, h * 0.38f
                                )
                                heroPrimaryWave.lineTo(w, h)
                                heroPrimaryWave.close()
                                drawPath(
                                    path = heroPrimaryWave,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            heroColors.primary.copy(alpha = if (heroColors.isDark) 0.26f else 0.16f),
                                            heroColors.secondary.copy(alpha = if (heroColors.isDark) 0.12f else 0.07f),
                                            Color.Transparent
                                        ),
                                        startY = h * 0.34f,
                                        endY = h
                                    )
                                )

                                // Soft frosted ribbon band hugging top-right edge for 3D depth
                                heroSheenBand.reset()
                                heroSheenBand.moveTo(w * 0.45f, 0f)
                                heroSheenBand.cubicTo(
                                    w * 0.64f, h * 0.30f,
                                    w * 0.84f, h * 0.18f,
                                    w, h * 0.50f
                                )
                                heroSheenBand.lineTo(w, 0f)
                                heroSheenBand.close()
                                drawPath(
                                    path = heroSheenBand,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (heroColors.isDark) 0.07f else 0.35f),
                                            heroColors.primary.copy(alpha = if (heroColors.isDark) 0.12f else 0.08f),
                                            Color.Transparent
                                        ),
                                        start = Offset(w, 0f),
                                        end = Offset(w * 0.45f, h * 0.5f)
                                    )
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .drawBehind {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    heroColors.primary.copy(alpha = if (heroColors.isDark) 0.28f else 0.18f),
                                                    Color.Transparent
                                                )
                                            ),
                                            radius = size.minDimension * 0.68f
                                        )
                                    }
                                    .border(2.dp, heroColors.brandGradient, CircleShape)
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                UserAvatarView(
                                    pictureUri = effectiveAvatarUri,
                                    size = 52.dp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(AccentOrange)
                                    .border(1.5.dp, SurfaceDark, CircleShape)
                                    .clickable { showEditProfileDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = "Change Picture",
                                    tint = OnNeoPrimary,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "@$displayName",
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${activeUser?.pronouns ?: "They/Them"} · ${activeUser?.age ?: 21}y",
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (displayBio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = displayBio,
                                    color = TextSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = DividerColor.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroStatCell(
                            icon = Icons.Default.LocalFireDepartment,
                            tint = HankyIconTint,
                            value = "${currentStreak}d",
                            label = "Streak",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(26.dp),
                            color = DividerColor.copy(alpha = 0.7f)
                        )
                        HeroStatCell(
                            icon = Icons.Default.CalendarToday,
                            tint = HankyIconTint,
                            value = "${dailyRecords.size}d",
                            label = "Logged",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(26.dp),
                            color = DividerColor.copy(alpha = 0.7f)
                        )
                        HeroStatCell(
                            icon = Icons.Default.Timer,
                            tint = HankyIconTint,
                            value = "%.1fh".format(activeUser?.dailyTargetHours ?: 6.0f),
                            label = "Goal/day",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Compact Horizontally Scrollable Badges Card (Latest First)
        item(key = "profile_badges") {
            ProfileBadgesPreviewCard(
                badges = badges,
                unseenCount = unseenBadgeCount,
                onOpenGallery = { clickedBadgeId ->
                    selectedBadgeIdForSheet = clickedBadgeId
                    showBadgesSheet = true
                }
            )
        }

        // Unified Tabbed Analytics Card (Focus Trend | Consistency Calendar)
        item(key = "profile_analytics") {
            ProfileAnalyticsCard(
                recordMap = recordMap,
                todayElapsedSec = todayElapsedSec,
                todayTargetSec = todayTargetSec,
                todayHasTasks = todayHasTasks
            )
        }

        // Compact Account Details + Settings Row Card
        item(key = "profile_credentials") {
            HankyCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountCompactLine(
                        icon = Icons.Default.Email,
                        tint = HankyIconTint,
                        label = "Email",
                        value = activeUser?.email ?: "focusmaster@hanky.app"
                    )
                    AccountCompactLine(
                        icon = Icons.Default.TrackChanges,
                        tint = HankyIconTint,
                        label = "Focus",
                        value = activeUser?.primaryGoal ?: "Deep Work & Coding"
                    )
                    val partner = activeUser?.accountabilityPartnerEmail
                    AccountCompactLine(
                        icon = Icons.Default.Security,
                        tint = HankyIconTint,
                        label = "Partner",
                        value = if (!partner.isNullOrBlank()) partner else "Not configured"
                    )
                }

                HorizontalDivider(color = DividerColor.copy(alpha = 0.7f))

                HankySettingRow(
                    icon = Icons.Default.Settings,
                    iconTint = HankyIconTint,
                    title = "Account & Security",
                    subtitle = "Password, policies, and sign out",
                    onClick = { showSettingsDialog = true }
                )
            }
        }
    }

    if (showBadgesSheet) {
        BadgesGallerySheet(
            badges = badges,
            weeklySummary = weeklyImprovement,
            initialSelectedBadgeId = selectedBadgeIdForSheet,
            onMarkAllSeen = {
                scope.launch { repo.markBadgesSeen() }
            },
            onDismiss = {
                showBadgesSheet = false
                selectedBadgeIdForSheet = null
            }
        )
    }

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

    if (showTermsDialog) {
        TermsAndPolicyDialog(
            onDismiss = { showTermsDialog = false }
        )
    }

    if (showSignOutDialog) {
        HankyAlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(18.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AccentRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign out of Hanky?", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Text(
                    text = "Your tasks, streak history, and preferences stay safely preserved on this device.",
                    color = TextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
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
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = OnAccentRed)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.SemiBold)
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
private fun HeroStatCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 15.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun AccountCompactLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(56.dp)
        )
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun UserAvatarView(
    pictureUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(
        initialValue = pictureUri?.let { avatarBitmapCache.get(it) },
        pictureUri
    ) {
        if (!pictureUri.isNullOrBlank() && (pictureUri.startsWith("content://") || pictureUri.startsWith("file://"))) {
            val cached = avatarBitmapCache.get(pictureUri)
            if (cached != null) {
                value = cached
                return@produceState
            }
            val decoded = withContext(Dispatchers.IO) {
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
                        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            android.graphics.BitmapFactory.decodeStream(stream, null, bounds)
                        }
                        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                        var sampleSize = 1
                        while (maxDim / sampleSize > 512) {
                            sampleSize *= 2
                        }
                        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            android.graphics.BitmapFactory.decodeStream(stream, null, opts)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
            if (decoded != null) {
                avatarBitmapCache.put(pictureUri, decoded)
            }
            value = decoded
        } else {
            value = null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(NeoInset)
            .border(BorderStroke(1.dp, DividerColor), CircleShape),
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeoInset),
                contentAlignment = Alignment.Center
            ) {
                HankyThemeImageLogo(
                    contentDescription = "Hanky Avatar",
                    modifier = Modifier.fillMaxSize(0.58f)
                )
            }
        } else {
            val (icon, tint, bg) = when (pictureUri) {
                "avatar_fire" -> Triple(Icons.Default.LocalFireDepartment, OnNeoPrimary, AccentOrange)
                "avatar_bolt" -> Triple(Icons.Default.Bolt, OnNeoPrimary, AccentBlue)
                "avatar_shield" -> Triple(Icons.Default.Shield, Color.White, Color(0xFF6B5B8C))
                "avatar_brain" -> Triple(Icons.Default.Psychology, OnAccentGreen, AccentGreen)
                "avatar_star" -> Triple(Icons.Default.Star, Color.White, Color(0xFFB37424))
                "avatar_target" -> Triple(Icons.Default.GpsFixed, OnAccentRed, AccentRed)
                else -> Triple(Icons.Default.Person, OnNeoPrimary, AccentOrange)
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
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPictureUri = uri.toString()
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    val presetAvatars = remember {
        listOf(
            "avatar_hanky", "avatar_fire", "avatar_bolt",
            "avatar_shield", "avatar_brain", "avatar_star", "avatar_target"
        )
    }
    val pronounOptions = remember { listOf("He/Him", "She/Her", "They/Them", "Ze/Zir", "Other") }
    val goalOptions = remember {
        listOf(
            "Deep Work & Coding",
            "Academics & Study",
            "Fitness & Health",
            "Startup & Business",
            "Creative & Writing"
        )
    }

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
                .fillMaxHeight(0.88f)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            HankySheetHeader(
                title = "Edit Profile",
                onDismiss = onDismiss
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (validationError != null) {
                    Text(validationError!!, color = AccentRed, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarView(pictureUri = selectedPictureUri, size = 56.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DividerColor)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentOrange)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Choose Photo", color = TextPrimary, fontSize = 12.5.sp)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetAvatars.forEach { avatarKey ->
                        val isSelected = selectedPictureUri == avatarKey
                        Box(
                            modifier = Modifier
                                .hankyInteractive(cornerRadius = 20.dp, pressScale = 0.92f) {
                                    selectedPictureUri = avatarKey
                                }
                                .then(
                                    if (isSelected) Modifier.border(2.dp, AccentOrange, CircleShape)
                                    else Modifier
                                )
                                .padding(2.dp)
                        ) {
                            UserAvatarView(pictureUri = avatarKey, size = 38.dp)
                        }
                    }
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        validationError = null
                    },
                    label = { Text("Username") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = hankyTextFieldColors(),
                        modifier = Modifier.weight(0.32f)
                    )
                    Column(modifier = Modifier.weight(0.68f)) {
                        Text("Pronouns", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pronounOptions.forEach { pronoun ->
                                HankyPillChip(
                                    label = pronoun,
                                    selected = pronouns == pronoun,
                                    onClick = { pronouns = pronoun }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio / Motto") },
                    shape = RoundedCornerShape(14.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Primary Focus", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        goalOptions.forEach { goal ->
                            HankyPillChip(
                                label = goal,
                                selected = primaryGoal == goal,
                                selectedColor = AccentBlue,
                                onClick = { primaryGoal = goal }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "Daily Goal: %.1f hrs".format(dailyTargetHours),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = dailyTargetHours,
                        onValueChange = { dailyTargetHours = it },
                        valueRange = 2f..14f,
                        steps = 11,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentOrange,
                            activeTrackColor = AccentOrange,
                            inactiveTrackColor = NeoInset
                        )
                    )
                }

                OutlinedTextField(
                    value = accountabilityPartnerEmail,
                    onValueChange = { accountabilityPartnerEmail = it },
                    label = { Text("Accountability Partner Email (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = OnNeoPrimary)
            ) {
                Text("Save Changes", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun ProfileAnalyticsCard(
    recordMap: Map<String, DailyRecordEntity>,
    todayElapsedSec: Long,
    todayTargetSec: Long,
    todayHasTasks: Boolean
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Trend, 1 = Calendar
    var selectedRangeIndex by remember { mutableIntStateOf(0) } // 0 = 7D, 1 = 14D
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }

    val colors = LocalHankyColors.current
    val tabShadow = resolve3DShadowColor(colors)
    val analyticsWavePath = remember { Path() }
    val analyticsCrestPath = remember { Path() }

    HankyCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    // Subtle, low-prominence curved ribbon tucked cleanly behind analytics content
                    analyticsWavePath.reset()
                    analyticsWavePath.moveTo(w * 0.36f, h)
                    analyticsWavePath.cubicTo(
                        w * 0.56f, h * 0.72f,
                        w * 0.78f, h * 0.88f,
                        w, h * 0.42f
                    )
                    analyticsWavePath.lineTo(w, h)
                    analyticsWavePath.close()
                    drawPath(
                        path = analyticsWavePath,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = if (colors.isDark) 0.06f else 0.04f),
                                colors.secondary.copy(alpha = if (colors.isDark) 0.03f else 0.02f),
                                Color.Transparent
                            ),
                            start = Offset(w, h * 0.42f),
                            end = Offset(w * 0.36f, h)
                        )
                    )

                    analyticsCrestPath.reset()
                    analyticsCrestPath.moveTo(w * 0.36f, h)
                    analyticsCrestPath.cubicTo(
                        w * 0.56f, h * 0.72f,
                        w * 0.78f, h * 0.88f,
                        w, h * 0.42f
                    )
                    drawPath(
                        path = analyticsCrestPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                colors.primary.copy(alpha = if (colors.isDark) 0.14f else 0.09f),
                                colors.secondary.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                            ),
                            startX = w * 0.36f,
                            endX = w
                        ),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                .padding(14.dp)
        ) {
            // Top bar: Compact Tab Switcher (Trend | Calendar) + Context Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(NeoInset)
                        .border(Card3DTokens.SubtleBorderWidth, DividerColor.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf("Trend", "Calendar").forEachIndexed { idx, label ->
                        val isSelected = selectedTab == idx
                        val pillShape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isSelected) {
                                        Modifier.shadow(
                                            elevation = 2.dp,
                                            shape = pillShape,
                                            clip = false,
                                            ambientColor = tabShadow,
                                            spotColor = tabShadow
                                        )
                                    } else Modifier
                                )
                                .hankyInteractive(cornerRadius = 8.dp, pressScale = 0.96f) {
                                    selectedTab = idx
                                }
                                .background(if (isSelected) SurfaceDark else Color.Transparent)
                                .then(
                                    if (isSelected) Modifier.border(Card3DTokens.SubtleBorderWidth, DividerColor.copy(alpha = 0.6f), pillShape)
                                    else Modifier
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("7D", "14D").forEachIndexed { index, label ->
                            HankyPillChip(
                                label = label,
                                selected = selectedRangeIndex == index,
                                onClick = { selectedRangeIndex = index }
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { currentMonth = currentMonth.minusMonths(1) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Month", tint = HankyIconTint, modifier = Modifier.size(16.dp))
                        }
                        if (currentMonth != YearMonth.now()) {
                            TextButton(
                                onClick = { currentMonth = YearMonth.now() },
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text("Today", color = AccentOrange, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        IconButton(
                            onClick = { currentMonth = currentMonth.plusMonths(1) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Month", tint = HankyIconTint, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180, easing = HankyEaseOut)) togetherWith
                        fadeOut(animationSpec = tween(140))
                },
                label = "profileAnalyticsTab"
            ) { tabIndex ->
                if (tabIndex == 0) {
                    FocusTrendContent(
                        selectedRangeIndex = selectedRangeIndex,
                        recordMap = recordMap,
                        todayElapsedSec = todayElapsedSec,
                        todayTargetSec = todayTargetSec
                    )
                } else {
                    ConsistencyCalendarContent(
                        currentMonth = currentMonth,
                        recordMap = recordMap,
                        todayElapsedSec = todayElapsedSec,
                        todayTargetSec = todayTargetSec,
                        todayHasTasks = todayHasTasks
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusTrendContent(
    selectedRangeIndex: Int,
    recordMap: Map<String, DailyRecordEntity>,
    todayElapsedSec: Long,
    todayTargetSec: Long
) {
    val daysCount = if (selectedRangeIndex == 0) 7 else 14
    val today = remember { LocalDate.now() }

    val dayStats = remember(daysCount, recordMap, todayElapsedSec, todayTargetSec) {
        (0 until daysCount).reversed().map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val dateStr = date.format(ISO_DATE_FORMATTER)
            val isToday = daysAgo == 0

            val (elapsedSec, targetSec) = if (isToday) {
                Pair(todayElapsedSec, todayTargetSec)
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

    Column(modifier = Modifier.fillMaxWidth()) {
        // Slim single-row summary strip including Peak day
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(NeoInset.copy(alpha = 0.6f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Total", color = TextSecondary, fontSize = 10.5.sp)
                val hours = totalMinutes / 60
                val mins = totalMinutes % 60
                Text(
                    text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Column {
                Text("Avg/d", color = TextSecondary, fontSize = 10.5.sp)
                val avgHrs = avgMinutesPerDay / 60
                val avgMins = avgMinutesPerDay % 60
                Text(
                    text = if (avgHrs > 0) "${avgHrs}h ${avgMins}m" else "${avgMins}m",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Column {
                Text("Trend", color = TextSecondary, fontSize = 10.5.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (growthPercentage > 0) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("+$growthPercentage%", fontWeight = FontWeight.Bold, color = AccentGreen, fontSize = 13.5.sp)
                    } else if (growthPercentage < 0) {
                        Icon(Icons.AutoMirrored.Filled.TrendingDown, contentDescription = null, tint = AccentRed, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("$growthPercentage%", fontWeight = FontWeight.Bold, color = AccentRed, fontSize = 13.5.sp)
                    } else {
                        Text("Steady", fontWeight = FontWeight.Bold, color = AccentBlue, fontSize = 13.5.sp)
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("Peak", color = TextSecondary, fontSize = 10.5.sp)
                val peakText = if (bestDay != null && bestDay.elapsedMinutes > 0) {
                    val bestHrs = bestDay.elapsedMinutes / 60
                    val bestMins = bestDay.elapsedMinutes % 60
                    if (bestHrs > 0) "${bestHrs}h ${bestMins}m" else "${bestMins}m"
                } else "—"
                Text(
                    text = peakText,
                    fontWeight = FontWeight.Bold,
                    color = AccentOrange,
                    fontSize = 13.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val chartColors = LocalHankyColors.current
        val textMeasurer = rememberTextMeasurer(cacheSize = 64)
        val valStyle = remember(chartColors) {
            TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
        val dayStyle = remember(chartColors) {
            TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
        }
        val dateStyle = remember(chartColors) {
            TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Normal)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            val count = dayStats.size.coerceAtLeast(1)
            val colW = size.width / count.toFloat()
            val topLabelH = 14.dp.toPx()
            val bottomAxisH = 29.dp.toPx()
            val maxBarH = (size.height - topLabelH - bottomAxisH).coerceAtLeast(20.dp.toPx())
            val barW = if (daysCount == 7) 18.dp.toPx() else 10.dp.toPx()
            val minBarH = 5.dp.toPx()
            val barBottom = topLabelH + maxBarH
            val cornerR = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            dayStats.forEachIndexed { idx, stat ->
                val centerX = colW * idx + colW / 2f
                val fraction = (stat.elapsedMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                val barH = (fraction * maxBarH).coerceAtLeast(minBarH)
                val barTop = barBottom - barH

                val barColor = when {
                    stat.elapsedMinutes == 0 -> chartColors.neoInset
                    stat.isGoalAchieved -> chartColors.successTone
                    else -> chartColors.primary
                }

                val topText = if (stat.elapsedMinutes > 0) {
                    if (stat.elapsedMinutes >= 60) "%.1fh".format(stat.elapsedMinutes / 60f)
                    else "${stat.elapsedMinutes}m"
                } else "·"
                val topColor = when {
                    stat.elapsedMinutes == 0 -> chartColors.textMuted
                    stat.isGoalAchieved -> chartColors.successTone
                    else -> chartColors.primary
                }
                val topMeasured = textMeasurer.measure(
                    text = topText,
                    style = valStyle.copy(color = topColor)
                )
                drawText(
                    textLayoutResult = topMeasured,
                    topLeft = Offset(
                        x = centerX - topMeasured.size.width / 2f,
                        y = (barTop - topMeasured.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                    )
                )

                val barLeft = centerX - barW / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barW, barH),
                    cornerRadius = cornerR
                )
                if (stat.isToday) {
                    drawRoundRect(
                        color = chartColors.primary,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barW, barH),
                        cornerRadius = cornerR,
                        style = Stroke(width = 1.25.dp.toPx())
                    )
                }

                val dayMeasured = textMeasurer.measure(
                    text = stat.dayLabel,
                    style = dayStyle.copy(
                        fontWeight = if (stat.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (stat.isToday) chartColors.primary else chartColors.textSecondary
                    )
                )
                drawText(
                    textLayoutResult = dayMeasured,
                    topLeft = Offset(
                        x = centerX - dayMeasured.size.width / 2f,
                        y = barBottom + 4.dp.toPx()
                    )
                )

                val dateMeasured = textMeasurer.measure(
                    text = stat.dateLabel,
                    style = dateStyle.copy(
                        color = if (stat.isToday) chartColors.primary else chartColors.textMuted
                    )
                )
                drawText(
                    textLayoutResult = dateMeasured,
                    topLeft = Offset(
                        x = centerX - dateMeasured.size.width / 2f,
                        y = barBottom + 4.dp.toPx() + dayMeasured.size.height + 1.dp.toPx()
                    )
                )
            }
        }
    }
}

@Composable
private fun ConsistencyCalendarContent(
    currentMonth: YearMonth,
    recordMap: Map<String, DailyRecordEntity>,
    todayElapsedSec: Long,
    todayTargetSec: Long,
    todayHasTasks: Boolean
) {
    val today = remember { LocalDate.now() }

    val firstDayOfMonth = currentMonth.atDay(1)
    val daysInMonth = currentMonth.lengthOfMonth()
    val startDayOffset = firstDayOfMonth.dayOfWeek.value - 1
    val dayNames = remember { listOf("M", "T", "W", "T", "F", "S", "S") }

    val (goalDaysCount, activeDaysCount) = remember(currentMonth, recordMap, todayElapsedSec, todayTargetSec, todayHasTasks) {
        var goalCount = 0
        var activeCount = 0
        for (day in 1..daysInMonth) {
            val date = currentMonth.atDay(day)
            val dateStr = date.format(ISO_DATE_FORMATTER)
            if (date.isEqual(today)) {
                if (todayHasTasks || todayElapsedSec > 0) {
                    activeCount++
                    if (todayTargetSec > 0 && (todayElapsedSec.toDouble() / todayTargetSec.toDouble()) >= 0.8) {
                        goalCount++
                    } else if (todayTargetSec == 0L && todayElapsedSec > 0) {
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

    Column(modifier = Modifier.fillMaxWidth()) {
        // Inline Month + Goal Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(NeoInset.copy(alpha = 0.6f))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = currentMonth.format(MONTH_YEAR_FORMATTER),
                color = AccentOrange,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (activeDaysCount > 0) {
                        "$goalDaysCount/$activeDaysCount · ${((goalDaysCount.toDouble() / activeDaysCount.toDouble()) * 100).toInt()}%"
                    } else {
                        "No tasks logged"
                    },
                    color = if (goalDaysCount > 0) AccentGreen else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            dayNames.forEach { dayName ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(dayName, color = TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        val totalSlots = startDayOffset + daysInMonth
        val totalWeeks = (totalSlots + 6) / 7
        val calColors = LocalHankyColors.current
        val dayMeasurer = rememberTextMeasurer(cacheSize = 48)
        val cellStates = remember(currentMonth, recordMap, todayElapsedSec, todayTargetSec, todayHasTasks) {
            (1..daysInMonth).map { dayNumber ->
                val cellDate = currentMonth.atDay(dayNumber)
                val dateStr = cellDate.format(ISO_DATE_FORMATTER)
                val isToday = cellDate.isEqual(today)
                val isFuture = cellDate.isAfter(today)
                val (isGoalAchieved, hasLoggedRecord) = when {
                    isToday -> {
                        val achieved = if (todayTargetSec > 0) (todayElapsedSec.toDouble() / todayTargetSec.toDouble()) >= 0.8 else todayElapsedSec > 0
                        Pair(achieved, todayHasTasks || todayElapsedSec > 0)
                    }
                    isFuture -> Pair(false, false)
                    else -> {
                        val record = recordMap[dateStr]
                        val achieved = record?.isStreakMaintained == true
                        val hasRecord = record != null && (record.activityCount > 0 || record.totalTargetSeconds > 0)
                        Pair(achieved, hasRecord)
                    }
                }
                Triple(dayNumber, isToday, when {
                    isGoalAchieved -> 1
                    hasLoggedRecord -> 2
                    isFuture -> 3
                    else -> 0
                })
            }
        }

        val rowHeightDp = 30.dp
        val rowGapDp = 4.dp
        val canvasHeight = rowHeightDp * totalWeeks + rowGapDp * (totalWeeks - 1).coerceAtLeast(0)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeight)
        ) {
            val gapPx = 5.dp.toPx()
            val cellW = (size.width - gapPx * 6f) / 7f
            val cellH = rowHeightDp.toPx()
            val cellR = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            val todayStroke = 1.4.dp.toPx()

            cellStates.forEach { (dayNumber, isToday, status) ->
                val slotIndex = startDayOffset + (dayNumber - 1)
                val weekIndex = slotIndex / 7
                val dayOfWeek = slotIndex % 7
                val left = dayOfWeek * (cellW + gapPx)
                val top = weekIndex * (cellH + gapPx)

                val (tileBg, tileTextColor) = when (status) {
                    1 -> Pair(calColors.successTone.copy(alpha = 0.16f), calColors.successTone)
                    2 -> Pair(calColors.penaltyRed.copy(alpha = 0.15f), calColors.penaltyRed)
                    3 -> Pair(Color.Transparent, calColors.textMuted.copy(alpha = 0.45f))
                    else -> Pair(calColors.neoInset.copy(alpha = 0.55f), calColors.textSecondary)
                }

                if (tileBg != Color.Transparent) {
                    drawRoundRect(
                        color = tileBg,
                        topLeft = Offset(left, top),
                        size = Size(cellW, cellH),
                        cornerRadius = cellR
                    )
                }
                if (isToday) {
                    drawRoundRect(
                        color = calColors.primary,
                        topLeft = Offset(left, top),
                        size = Size(cellW, cellH),
                        cornerRadius = cellR,
                        style = Stroke(width = todayStroke)
                    )
                }

                val textMeasured = dayMeasurer.measure(
                    text = dayNumber.toString(),
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = if (isToday || status == 1 || status == 2) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) calColors.primary else tileTextColor
                    )
                )
                drawText(
                    textLayoutResult = textMeasured,
                    topLeft = Offset(
                        x = left + (cellW - textMeasured.size.width) / 2f,
                        y = top + (cellH - textMeasured.size.height) / 2f
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CalendarLegendItem(color = AccentGreen, label = "Goal ≥80%")
            CalendarLegendItem(color = AccentRed, label = "Missed")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(1.4.dp, AccentOrange, RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Today", color = TextSecondary, fontSize = 10.sp)
            }
            CalendarLegendItem(color = NeoInset, label = "None")
        }
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = TextSecondary, fontSize = 10.sp)
    }
}
