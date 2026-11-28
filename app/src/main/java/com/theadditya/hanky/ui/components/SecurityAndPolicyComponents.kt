package com.theadditya.hanky.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.model.UserEntity
import com.theadditya.hanky.data.security.SecurityUtils
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Clean Password Strength Indicator showing segmented bar & rules checklist.
 */
@Composable
fun PasswordStrengthIndicator(
    password: String,
    modifier: Modifier = Modifier
) {
    if (password.isEmpty()) return

    val validation = remember(password) { SecurityUtils.validatePassword(password) }
    val rules = validation.getRules()

    val (barColor, labelColor) = when (validation.strengthScore) {
        0, 1 -> Pair(AccentRed, AccentRed)
        2 -> Pair(AccentOrange, AccentOrange)
        3, 4 -> Pair(Color(0xFFD99E4E), Color(0xFFD99E4E))
        else -> Pair(AccentGreen, AccentGreen)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NeoInset)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password strength",
                fontSize = 12.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = validation.strengthLabel,
                fontSize = 12.sp,
                color = labelColor,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (i in 1..5) {
                val isFilled = validation.strengthScore >= i
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isFilled) barColor else NeoBorder)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        rules.forEach { rule ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = if (rule.isMet) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (rule.isMet) AccentGreen else TextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = rule.title,
                    fontSize = 11.5.sp,
                    color = if (rule.isMet) TextPrimary else TextSecondary
                )
            }
        }
    }
}

@Composable
fun TermsAndPolicyDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HankyCard(
            containerColor = SurfaceDark,
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.84f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                HankySheetHeader(
                    title = "Terms & Policy",
                    subtitle = "Accountability rules and local privacy",
                    onDismiss = onDismiss
                )

                HorizontalDivider(color = DividerColor)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    PolicySection(
                        title = "1. Zero-Excuses Accountability Contract",
                        content = "By creating an account or logging into Hanky, you voluntarily bind yourself to a strict productivity contract. Once daily tasks are scheduled, they CANNOT be canceled, deleted, or marked complete early. You agree that finishing what you start is non-negotiable."
                    )
                    PolicySection(
                        title = "2. Anti-Distraction Enforcement & Penalties",
                        content = "During an active focus session, Hanky monitors foreground apps. Accessing designated distraction apps automatically pauses your session and levies a mandatory punitive time addition (+15m, +30m, or +45m) to your remaining required focus duration. You cannot unlock the finish button until every penalty second is served."
                    )
                    PolicySection(
                        title = "3. The 80% Midnight Streak Rule",
                        content = "At midnight (23:59), Hanky computes your completion ratio. If you completed less than 80% of your committed daily task hours, or if you failed to schedule any commitments for the day, your continuous streak resets to 0. Hanky does not offer grace passes or unearned streak freezes."
                    )
                    PolicySection(
                        title = "4. Strict Offline Mode & Deep Work Gating",
                        content = "Tasks designated as 'Strict Offline Mode' require Wi-Fi and Mobile Data to be completely disabled before the session can begin. Reconnecting during an active offline session violates your focus policy."
                    )
                    PolicySection(
                        title = "5. Local-First Privacy & Security",
                        content = "Hanky operates offline-first. Your credentials, password hashes, focus logs, and preferences are stored exclusively on your device in a local Room SQLite database. Passwords are never stored in plain text and are secured using salted SHA-256 cryptographic hashing. Hanky does not track, monetize, or transmit your personal data to external advertisers."
                    )
                    PolicySection(
                        title = "6. Accountability Partner Communications",
                        content = "If you configure an Accountability Partner Email, it is used for emergency identity verification during password resets and accountability tracking."
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = OnNeoPrimary)
                ) {
                    Text("I Understand", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PolicySection(title: String, content: String) {
    Column(modifier = Modifier.padding(bottom = 14.dp)) {
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            fontSize = 13.5.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = content,
            color = TextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
fun ForgotPasswordDialog(
    onDismiss: () -> Unit,
    onResetSuccess: (String) -> Unit
) {
    val repo = HankyApplication.instance.repository
    val scope = rememberCoroutineScope()

    var identifier by remember { mutableStateOf("") }
    var recoveryVerification by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        HankyCard(
            containerColor = SurfaceDark,
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HankySheetHeader(
                    title = "Reset Password",
                    subtitle = "Verify your identity to set a new password",
                    onDismiss = onDismiss
                )

                AnimatedVisibility(visible = errorMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AccentRed.copy(alpha = 0.12f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(errorMessage ?: "", color = AccentRed, fontSize = 12.sp)
                    }
                }

                OutlinedTextField(
                    value = identifier,
                    onValueChange = {
                        identifier = it
                        errorMessage = null
                    },
                    label = { Text("Email or Username") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = recoveryVerification,
                    onValueChange = {
                        recoveryVerification = it
                        errorMessage = null
                    },
                    label = { Text("Partner or Registered Email") },
                    leadingIcon = { Icon(Icons.Default.Security, contentDescription = null, tint = AccentOrange) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorMessage = null
                    },
                    label = { Text("New Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                PasswordStrengthIndicator(password = newPassword)

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                    },
                    label = { Text("Confirm Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary) },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        if (newPassword != confirmPassword) {
                            errorMessage = "Passwords do not match."
                            return@Button
                        }
                        val validation = SecurityUtils.validatePassword(newPassword)
                        if (!validation.isValid) {
                            errorMessage = "New password does not meet all security requirements."
                            return@Button
                        }

                        scope.launch {
                            isLoading = true
                            val result = repo.resetPassword(
                                identifier = identifier,
                                recoveryVerification = recoveryVerification,
                                newPassword = newPassword
                            )
                            isLoading = false
                            result.onSuccess {
                                onResetSuccess("Password reset successfully. Please sign in.")
                            }.onFailure { error ->
                                errorMessage = error.message ?: "Password reset failed."
                            }
                        }
                    },
                    enabled = !isLoading && identifier.isNotBlank() && recoveryVerification.isNotBlank() && newPassword.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = OnNeoPrimary)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = OnNeoPrimary, modifier = Modifier.size(19.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Reset Password", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun ChangePasswordDialog(
    userId: Long,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val repo = HankyApplication.instance.repository
    val scope = rememberCoroutineScope()

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        HankyCard(
            containerColor = SurfaceDark,
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HankySheetHeader(
                    title = "Change Password",
                    subtitle = "Choose a strong new password",
                    onDismiss = onDismiss
                )

                AnimatedVisibility(visible = errorMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AccentRed.copy(alpha = 0.12f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(errorMessage ?: "", color = AccentRed, fontSize = 12.sp)
                    }
                }

                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        errorMessage = null
                    },
                    label = { Text("Current Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary) },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorMessage = null
                    },
                    label = { Text("New Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = AccentOrange) },
                    trailingIcon = {
                        IconButton(onClick = { showPasswords = !showPasswords }) {
                            Icon(
                                if (showPasswords) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                PasswordStrengthIndicator(password = newPassword)

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                    },
                    label = { Text("Confirm New Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary) },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = hankyTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        if (newPassword != confirmPassword) {
                            errorMessage = "New passwords do not match."
                            return@Button
                        }
                        val validation = SecurityUtils.validatePassword(newPassword)
                        if (!validation.isValid) {
                            errorMessage = "New password does not meet strong security requirements."
                            return@Button
                        }

                        scope.launch {
                            isLoading = true
                            val result = repo.changePassword(
                                userId = userId,
                                currentPassword = currentPassword,
                                newPassword = newPassword
                            )
                            isLoading = false
                            result.onSuccess {
                                onSuccess()
                            }.onFailure { error ->
                                errorMessage = error.message ?: "Failed to update password."
                            }
                        }
                    },
                    enabled = !isLoading && currentPassword.isNotBlank() && newPassword.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = OnNeoPrimary)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = OnNeoPrimary, modifier = Modifier.size(19.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Update Password", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsDialog(
    activeUser: UserEntity?,
    onDismiss: () -> Unit,
    onChangePassword: () -> Unit,
    onViewTerms: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showPrivacyInfo by remember { mutableStateOf(false) }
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            HankySheetHeader(
                title = "Account & Security",
                subtitle = "@${activeUser?.username ?: "focus_master"} · ${activeUser?.email ?: "focusmaster@hanky.app"}",
                onDismiss = onDismiss
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HankySectionHeader(title = "Security")
                HankyCard(cornerRadius = 16.dp) {
                    HankySettingRow(
                        icon = Icons.Default.Lock,
                        iconTint = AccentOrange,
                        title = "Change Password",
                        subtitle = "Requires current password",
                        onClick = onChangePassword
                    )
                    HorizontalDivider(color = DividerColor)
                    val partner = activeUser?.accountabilityPartnerEmail
                    HankySettingRow(
                        icon = Icons.Default.Security,
                        iconTint = AccentGreen,
                        title = "Recovery Partner",
                        subtitle = if (!partner.isNullOrBlank()) partner else "Not configured (editable in Profile)",
                        showChevron = false
                    )
                }

                HankySectionHeader(title = "Appearance")
                ThemeAndPaletteSelectorCard()

                HankySectionHeader(title = "Legal & Privacy")
                HankyCard(cornerRadius = 16.dp) {
                    HankySettingRow(
                        icon = Icons.Default.Description,
                        iconTint = TextPrimary,
                        title = "Terms & Policy",
                        subtitle = "Accountability rules & 80% streak policy",
                        onClick = onViewTerms
                    )
                    HorizontalDivider(color = DividerColor)
                    HankySettingRow(
                        icon = Icons.Default.Shield,
                        iconTint = AccentBlue,
                        title = "Local-First Privacy",
                        subtitle = "100% on-device SQLite, zero tracking",
                        trailingContent = {
                            Icon(
                                if (showPrivacyInfo) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = { showPrivacyInfo = !showPrivacyInfo }
                    )
                    AnimatedVisibility(visible = showPrivacyInfo) {
                        Text(
                            text = "All credentials (salted SHA-256), tasks, and logs stay strictly on your phone in a local Room SQLite database with zero third-party telemetry.",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 17.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NeoInset.copy(alpha = 0.6f))
                                .padding(14.dp)
                        )
                    }
                }

                HankySectionHeader(title = "Maintenance")
                HankyCard(cornerRadius = 16.dp) {
                    val playbackMode by com.theadditya.hanky.service.AlarmSoundController.playbackMode.collectAsState()
                    val isTestingNotif = playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.TESTING_NOTIFICATION

                    HankySettingRow(
                        icon = Icons.Default.NotificationsActive,
                        iconTint = AccentOrange,
                        title = "Test Alert Sound",
                        subtitle = "Preview notification chime",
                        trailingContent = {
                            FilledTonalButton(
                                onClick = {
                                    if (isTestingNotif) {
                                        com.theadditya.hanky.service.InactivityReceiver.stopActiveRingtone(context)
                                    } else {
                                        com.theadditya.hanky.service.InactivityReminderManager.triggerTestChime(context)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isTestingNotif) AccentRed.copy(alpha = 0.15f) else AccentOrange.copy(alpha = 0.14f),
                                    contentColor = if (isTestingNotif) AccentRed else AccentOrange
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    if (isTestingNotif) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isTestingNotif) "Stop" else "Test", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                    HorizontalDivider(color = DividerColor)
                    HankySettingRow(
                        icon = Icons.Default.DeleteSweep,
                        iconTint = TextSecondary,
                        title = "Clear Cache",
                        subtitle = "Free temporary files",
                        trailingContent = {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.cacheDir.deleteRecursively()
                                        Toast.makeText(context, "Temporary cache cleared.", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, "Cache already clean.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NeoBorder),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Clear", fontSize = 12.sp, color = TextPrimary)
                            }
                        }
                    )
                }

                Button(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentRed.copy(alpha = 0.14f),
                        contentColor = AccentRed
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                }
            }
        }
    }
}
