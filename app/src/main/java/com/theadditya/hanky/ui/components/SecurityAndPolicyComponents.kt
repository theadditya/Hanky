package com.theadditya.hanky.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.text.input.KeyboardType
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
 * Real-time Password Strength Indicator showing segmented bar & rules checklist.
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
        3, 4 -> Pair(Color(0xFFFFC107), Color(0xFFFFC107))
        else -> Pair(AccentGreen, AccentGreen)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkBackground.copy(alpha = 0.7f))
            .padding(12.dp)
    ) {
        // Strength bar row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password Strength",
                fontSize = 12.sp,
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = validation.strengthLabel,
                fontSize = 12.sp,
                color = labelColor,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 5-segment bar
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
                        .background(if (isFilled) barColor else CardBackground)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Checklist of rules
        rules.forEach { rule ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = if (rule.isMet) Icons.Default.CheckCircle else Icons.Default.Cancel,
                    contentDescription = null,
                    tint = if (rule.isMet) AccentGreen else TextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = rule.title,
                    fontSize = 11.sp,
                    color = if (rule.isMet) TextPrimary else TextSecondary.copy(alpha = 0.7f),
                    fontWeight = if (rule.isMet) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

/**
 * Hanky Terms of Service & Ruthless Accountability Policy Modal Dialog.
 */
@Composable
fun TermsAndPolicyDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, NeoBorder),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = AccentOrange,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Terms & Accountability Policy",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                HorizontalDivider(
                    color = CardBackground,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // Scrollable Body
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
                        content = "Hanky operates offline-first. Your credentials, password hashes, focus logs, and preferences are stored exclusively on your device in an encrypted Room SQLite database. Passwords are never stored in plain text and are secured using salted SHA-256 cryptographic hashing. Hanky does not track, monetize, or transmit your personal data to external advertisers."
                    )

                    PolicySection(
                        title = "6. Accountability Partner Communications",
                        content = "If you configure an Accountability Partner Email, it will strictly be utilized for progress and milestone reporting and emergency identity verification for password resets. No unsolicited spam is ever generated."
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                ) {
                    Text("I Understand & Accept", fontWeight = FontWeight.Bold, color = Color.White)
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
            fontWeight = FontWeight.Bold,
            color = AccentOrange,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = content,
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

/**
 * Forgot Password Dialog supporting identity verification and strong password reset.
 */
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
    var hasPartnerConfigured by remember { mutableStateOf<Boolean?>(null) }
    var partnerHint by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, NeoBorder),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = AccentOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Reset Password",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 17.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = TextSecondary)
                    }
                }

                Text(
                    text = "Verify your account identity to set a new strong password.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Error Banner
                AnimatedVisibility(visible = errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(errorMessage ?: "", color = AccentRed, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // 1. Account Identifier
                OutlinedTextField(
                    value = identifier,
                    onValueChange = {
                        identifier = it
                        errorMessage = null
                        hasPartnerConfigured = null
                    },
                    label = { Text("Registered Email or Username") },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, tint = TextSecondary)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = DarkBackground,
                        unfocusedContainerColor = DarkBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 2. Identity Verification Field
                OutlinedTextField(
                    value = recoveryVerification,
                    onValueChange = {
                        recoveryVerification = it
                        errorMessage = null
                    },
                    label = { Text("Accountability Partner Email or Registered Email") },
                    placeholder = { Text("Confirm partner or account email") },
                    leadingIcon = {
                        Icon(Icons.Default.Security, contentDescription = null, tint = AccentOrange)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = DarkBackground,
                        unfocusedContainerColor = DarkBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 3. New Strong Password
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorMessage = null
                    },
                    label = { Text("New Strong Password") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary)
                    },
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = DarkBackground,
                        unfocusedContainerColor = DarkBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                PasswordStrengthIndicator(password = newPassword, modifier = Modifier.padding(top = 8.dp))

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Confirm Password
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                    },
                    label = { Text("Confirm New Password") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary)
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = DarkBackground,
                        unfocusedContainerColor = DarkBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Submit Button
                Button(
                    onClick = {
                        if (newPassword != confirmPassword) {
                            errorMessage = "Passwords do not match."
                            return@Button
                        }
                        val validation = SecurityUtils.validatePassword(newPassword)
                        if (!validation.isValid) {
                            errorMessage = "New password does not meet all strong security requirements."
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
                                onResetSuccess("Password reset successfully! Please log in with your new password.")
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
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Reset Password & Lock In", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Change Password Dialog for Authenticated Users in Settings.
 */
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
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, NeoBorder),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = AccentOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Change Password",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 17.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = TextSecondary)
                    }
                }

                Text(
                    text = "Update your credentials with a ruthlessly strong password.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedVisibility(visible = errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(errorMessage ?: "", color = AccentRed, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // Current Password
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        errorMessage = null
                    },
                    label = { Text("Current Password") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary)
                    },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = DarkBackground,
                        unfocusedContainerColor = DarkBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // New Password
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorMessage = null
                    },
                    label = { Text("New Strong Password") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = AccentOrange)
                    },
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = DarkBackground,
                        unfocusedContainerColor = DarkBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                PasswordStrengthIndicator(password = newPassword, modifier = Modifier.padding(top = 8.dp))

                Spacer(modifier = Modifier.height(10.dp))

                // Confirm New Password
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                    },
                    label = { Text("Confirm New Password") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary)
                    },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBackground,
                        focusedContainerColor = DarkBackground,
                        unfocusedContainerColor = DarkBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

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
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Update Password", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Comprehensive Account & Experience Settings Dialog (replaces raw Sign Out in Profile).
 */
@Composable
fun AccountSettingsDialog(
    activeUser: UserEntity?,
    onDismiss: () -> Unit,
    onChangePassword: () -> Unit,
    onViewTerms: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPrivacyInfo by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, NeoBorder),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = AccentOrange)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Settings & Preferences",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 17.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = TextSecondary)
                    }
                }

                HorizontalDivider(color = CardBackground, modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Account & Security Section
                    Text(
                        text = "ACCOUNT & CREDENTIALS",
                        color = AccentOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column {
                            // User info summary
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("@${activeUser?.username ?: "focus_master"}", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                    Text(activeUser?.email ?: "focusmaster@hanky.app", color = TextSecondary, fontSize = 11.sp)
                                }
                            }

                            HorizontalDivider(color = DarkBackground)

                            // Change Password action
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onChangePassword() }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Change Password", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Enforce strong password rules", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }

                            HorizontalDivider(color = DarkBackground)

                            // Account Recovery partner display
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Emergency Recovery Partner", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    val partner = activeUser?.accountabilityPartnerEmail
                                    Text(
                                        text = if (!partner.isNullOrBlank()) partner else "Not configured (Editable in Profile)",
                                        color = if (!partner.isNullOrBlank()) AccentGreen else TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // 2. Theme & Color Styling
                    ThemeAndPaletteSelectorCard()

                    // 3. Legal & Policies Section
                    Text(
                        text = "LEGAL & ACCOUNTABILITY POLICIES",
                        color = AccentOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NeoBorder)
                    ) {
                        Column {
                            // Terms of Service
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onViewTerms() }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Description, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Terms & Accountability Policy", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Zero-excuses contract & penalty rules", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }

                            HorizontalDivider(color = DarkBackground)

                            // Privacy Transparency
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPrivacyInfo = !showPrivacyInfo }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Privacy & Offline Storage", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("100% on-device SQLite, zero tracking", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                Icon(
                                    if (showPrivacyInfo) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedVisibility(visible = showPrivacyInfo) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DarkBackground.copy(alpha = 0.5f))
                                        .padding(14.dp)
                                ) {
                                    Text(
                                        text = "Your data stays on your device. Hanky stores all credentials (salted SHA-256), activity logs, and preferences strictly in your local SQLite Room database. No analytics, tracking SDKs, or external advertising services are included.",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    // 3. App Experience & Performance Section
                    Text(
                        text = "APP EXPERIENCE & DISCIPLINE",
                        color = AccentOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column {
                            // Test Inactivity Notification Tone
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val playbackMode by com.theadditya.hanky.service.AlarmSoundController.playbackMode.collectAsState()
                                val isTestingNotif = playbackMode == com.theadditya.hanky.service.AlarmSoundController.PlaybackMode.TESTING_NOTIFICATION

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Focus Nudge Notification", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Preview notification tone & alert", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (isTestingNotif) {
                                            com.theadditya.hanky.service.InactivityReceiver.stopActiveRingtone(context)
                                        } else {
                                            com.theadditya.hanky.service.InactivityReminderManager.triggerTestChime(context)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isTestingNotif) AccentRed else AccentOrange
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(
                                        if (isTestingNotif) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isTestingNotif) "Stop" else "Test", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(color = DarkBackground)

                            // Clear Temp Cache
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Clear Temporary Cache", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Free cached images and temporary files", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        try {
                                            context.cacheDir.deleteRecursively()
                                            Toast.makeText(context, "Temporary cache cleared.", Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Cache already clean.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                                ) {
                                    Text("Clear", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // 4. Session & Sign Out (Danger Zone)
                    Text(
                        text = "SESSION & LOG OUT",
                        color = AccentRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Button(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentRed.copy(alpha = 0.18f))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Log Out / Sign Out of Hanky", color = AccentRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
