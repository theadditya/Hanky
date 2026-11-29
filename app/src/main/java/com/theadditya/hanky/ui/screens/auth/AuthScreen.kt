package com.theadditya.hanky.ui.screens.auth

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.R
import com.theadditya.hanky.data.security.SecurityUtils
import com.theadditya.hanky.ui.components.ForgotPasswordDialog
import com.theadditya.hanky.ui.components.HankyButton
import com.theadditya.hanky.ui.components.HankyCard
import com.theadditya.hanky.ui.components.HankyEaseOut
import com.theadditya.hanky.ui.components.HankyPillChip
import com.theadditya.hanky.ui.components.HankyThemeImageLogo
import com.theadditya.hanky.ui.components.PasswordStrengthIndicator
import com.theadditya.hanky.ui.components.TermsAndPolicyDialog
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.components.hankyInteractive
import com.theadditya.hanky.ui.components.hankyTextFieldColors
import com.theadditya.hanky.ui.components.resolve3DShadowColor
import com.theadditya.hanky.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val repo = HankyApplication.instance.repository
    val scope = rememberCoroutineScope()

    var isLoginTab by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    var signupEmail by remember { mutableStateOf("") }
    var signupUsername by remember { mutableStateOf("") }
    var signupPassword by remember { mutableStateOf("") }
    var showSignupPassword by remember { mutableStateOf(false) }
    var signupPronouns by remember { mutableStateOf("They/Them") }
    var signupAgeText by remember { mutableStateOf("21") }
    var signupPrimaryGoal by remember { mutableStateOf("Deep Work & Coding") }
    var signupAccountabilityPartner by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }

    var showTermsDialog by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val pronounOptions = remember { listOf("He/Him", "She/Her", "They/Them", "Other") }
    val goalOptions = remember {
        listOf(
            "Deep Work & Coding",
            "Academics & Study",
            "Fitness & Health",
            "Startup & Business",
            "Creative & Writing"
        )
    }

    val authColors = LocalHankyColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .hankyAmbientBackground()
            .drawBehind {
                val c = Offset(size.width / 2f, 92.dp.toPx())
                drawCircle(
                    color = authColors.primary.copy(alpha = if (authColors.isDark) 0.12f else 0.08f),
                    radius = 72.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = authColors.secondary.copy(alpha = if (authColors.isDark) 0.08f else 0.05f),
                    radius = 104.dp.toPx(),
                    center = c,
                    style = Stroke(width = 0.85.dp.toPx())
                )
            }
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        HankyThemeImageLogo(
            contentDescription = "Hanky Logo",
            modifier = Modifier.size(74.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Hanky",
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary,
            letterSpacing = (-0.5).sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "Time to sweat more",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Modern Segmented Switch
        val switchColors = LocalHankyColors.current
        val tabShadow = resolve3DShadowColor(switchColors)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(NeoInset)
                .border(Card3DTokens.SubtleBorderWidth, DividerColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val loginBg by animateColorAsState(
                targetValue = if (isLoginTab) SurfaceDark else Color.Transparent,
                animationSpec = tween(180),
                label = "loginTabBg"
            )
            val signupBg by animateColorAsState(
                targetValue = if (!isLoginTab) SurfaceDark else Color.Transparent,
                animationSpec = tween(180),
                label = "signupTabBg"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (isLoginTab) {
                            Modifier.shadow(
                                elevation = 3.dp,
                                shape = RoundedCornerShape(10.dp),
                                clip = false,
                                ambientColor = tabShadow,
                                spotColor = tabShadow
                            )
                        } else Modifier
                    )
                    .hankyInteractive(cornerRadius = 10.dp, pressScale = 0.97f) {
                        isLoginTab = true
                        errorMessage = null
                    }
                    .background(loginBg)
                    .then(
                        if (isLoginTab) Modifier.border(Card3DTokens.SubtleBorderWidth, DividerColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        else Modifier
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log In",
                    fontWeight = if (isLoginTab) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isLoginTab) TextPrimary else TextSecondary,
                    fontSize = 13.5.sp
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (!isLoginTab) {
                            Modifier.shadow(
                                elevation = 3.dp,
                                shape = RoundedCornerShape(10.dp),
                                clip = false,
                                ambientColor = tabShadow,
                                spotColor = tabShadow
                            )
                        } else Modifier
                    )
                    .hankyInteractive(cornerRadius = 10.dp, pressScale = 0.97f) {
                        isLoginTab = false
                        errorMessage = null
                    }
                    .background(signupBg)
                    .then(
                        if (!isLoginTab) Modifier.border(Card3DTokens.SubtleBorderWidth, DividerColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        else Modifier
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Create Account",
                    fontWeight = if (!isLoginTab) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (!isLoginTab) TextPrimary else TextSecondary,
                    fontSize = 13.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (successMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentGreen.copy(alpha = 0.12f))
                    .border(1.dp, AccentGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(successMessage!!, color = AccentGreen, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }
        }

        if (errorMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentRed.copy(alpha = 0.12f))
                    .border(1.dp, AccentRed.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(errorMessage!!, color = AccentRed, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }
        }

        HankyCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            AnimatedContent(
                targetState = isLoginTab,
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally(tween(240, easing = HankyEaseOut)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(240, easing = HankyEaseOut)) { it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(160)))
                    }
                },
                label = "authFormTransition"
            ) { loginMode ->
                if (loginMode) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Welcome back",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Sign in to access your streak and daily tasks.",
                            color = TextSecondary,
                            fontSize = 12.5.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = loginIdentifier,
                            onValueChange = {
                                loginIdentifier = it
                                errorMessage = null
                                successMessage = null
                            },
                            label = { Text("Email or Username") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = HankyIconTint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = hankyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = {
                                loginPassword = it
                                errorMessage = null
                                successMessage = null
                            },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = HankyIconTint) },
                            trailingIcon = {
                                IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                    Icon(
                                        if (showLoginPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = HankyIconTint
                                    )
                                }
                            },
                            visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = hankyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    showForgotPasswordDialog = true
                                    errorMessage = null
                                }
                            ) {
                                Text("Forgot password?", color = AccentOrange, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        HankyButton(
                            onClick = {
                                scope.launch {
                                    isLoading = true
                                    val result = repo.login(loginIdentifier, loginPassword)
                                    isLoading = false
                                    result.onSuccess {
                                        onAuthSuccess()
                                    }.onFailure { error ->
                                        errorMessage = error.message ?: "Authentication failed"
                                    }
                                }
                            },
                            enabled = !isLoading,
                            containerColor = AccentOrange,
                            contentColor = OnNeoPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = OnNeoPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Log In", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("By logging in, you accept ", color = TextSecondary, fontSize = 11.5.sp)
                            Text(
                                text = "Terms & Policy",
                                color = AccentOrange,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showTermsDialog = true }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Create your profile",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 17.sp
                            )
                            Text(
                                text = "Everything stays locally on your device.",
                                color = TextSecondary,
                                fontSize = 12.5.sp
                            )
                        }

                        OutlinedTextField(
                            value = signupEmail,
                            onValueChange = {
                                signupEmail = it
                                errorMessage = null
                            },
                            label = { Text("Email") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = HankyIconTint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = hankyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = signupUsername,
                            onValueChange = {
                                signupUsername = it
                                errorMessage = null
                            },
                            label = { Text("Username") },
                            leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = HankyIconTint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = hankyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = signupPassword,
                            onValueChange = {
                                signupPassword = it
                                errorMessage = null
                            },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = HankyIconTint) },
                            trailingIcon = {
                                IconButton(onClick = { showSignupPassword = !showSignupPassword }) {
                                    Icon(
                                        if (showSignupPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = HankyIconTint
                                    )
                                }
                            },
                            visualTransformation = if (showSignupPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = hankyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        PasswordStrengthIndicator(password = signupPassword)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = signupAgeText,
                                onValueChange = { signupAgeText = it.filter { ch -> ch.isDigit() } },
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
                                            selected = signupPronouns == pronoun,
                                            onClick = { signupPronouns = pronoun }
                                        )
                                    }
                                }
                            }
                        }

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
                                        selected = signupPrimaryGoal == goal,
                                        selectedColor = AccentBlue,
                                        onClick = { signupPrimaryGoal = goal }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = signupAccountabilityPartner,
                            onValueChange = { signupAccountabilityPartner = it },
                            label = { Text("Partner Email (Optional)") },
                            leadingIcon = { Icon(Icons.Default.Security, contentDescription = null, tint = HankyIconTint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = hankyTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { acceptedTerms = !acceptedTerms }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = acceptedTerms,
                                onCheckedChange = { acceptedTerms = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = AccentOrange,
                                    uncheckedColor = TextSecondary,
                                    checkmarkColor = OnNeoPrimary
                                )
                            )
                            Text("I accept ", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = "Terms & Policy",
                                color = AccentOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showTermsDialog = true }
                            )
                        }

                        HankyButton(
                            onClick = {
                                if (!acceptedTerms) {
                                    errorMessage = "Please accept the Terms & Policy to register."
                                    return@HankyButton
                                }
                                val passValidation = SecurityUtils.validatePassword(signupPassword)
                                if (!passValidation.isValid) {
                                    errorMessage = "Password must be 8+ characters with uppercase, lowercase, number, and symbol."
                                    return@HankyButton
                                }

                                val ageInt = signupAgeText.toIntOrNull() ?: 21
                                scope.launch {
                                    isLoading = true
                                    val result = repo.signUp(
                                        email = signupEmail,
                                        username = signupUsername,
                                        password = signupPassword,
                                        pronouns = signupPronouns,
                                        age = ageInt,
                                        primaryGoal = signupPrimaryGoal,
                                        accountabilityPartnerEmail = signupAccountabilityPartner
                                    )
                                    isLoading = false
                                    result.onSuccess {
                                        onAuthSuccess()
                                    }.onFailure { error ->
                                        errorMessage = error.message ?: "Registration failed"
                                    }
                                }
                            },
                            enabled = !isLoading,
                            containerColor = AccentOrange,
                            contentColor = OnNeoPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = OnNeoPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Create Account", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        HankyButton(
            onClick = {
                scope.launch {
                    val existing = repo.getActiveUserSync()
                    if (existing != null) {
                        repo.preferences.setLoggedInUser(existing.id)
                        onAuthSuccess()
                    } else {
                        val result = repo.signUp(
                            email = "focusmaster@hanky.app",
                            username = "focus_master",
                            password = "FocusMaster2026!",
                            pronouns = "They/Them",
                            age = 22,
                            primaryGoal = "Deep Work & Coding"
                        )
                        result.onSuccess { onAuthSuccess() }
                            .onFailure {
                                repo.login("focus_master", "FocusMaster2026!")
                                onAuthSuccess()
                            }
                    }
                }
            },
            containerColor = SurfaceDark,
            contentColor = TextPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Quick Start (Offline Demo)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            onDismiss = { showForgotPasswordDialog = false },
            onResetSuccess = { message ->
                showForgotPasswordDialog = false
                isLoginTab = true
                successMessage = message
            }
        )
    }

    if (showTermsDialog) {
        TermsAndPolicyDialog(
            onDismiss = { showTermsDialog = false }
        )
    }
}
