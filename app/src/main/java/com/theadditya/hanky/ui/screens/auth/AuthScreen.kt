package com.theadditya.hanky.ui.screens.auth

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.theadditya.hanky.ui.components.PasswordStrengthIndicator
import com.theadditya.hanky.ui.components.TermsAndPolicyDialog
import com.theadditya.hanky.ui.components.neoBrutalShadow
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

    // Login Form State
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    // Sign Up Form State
    var signupEmail by remember { mutableStateOf("") }
    var signupUsername by remember { mutableStateOf("") }
    var signupPassword by remember { mutableStateOf("") }
    var showSignupPassword by remember { mutableStateOf(false) }
    var signupPronouns by remember { mutableStateOf("They/Them") }
    var signupAgeText by remember { mutableStateOf("21") }
    var signupPrimaryGoal by remember { mutableStateOf("Deep Work & Coding") }
    var signupAccountabilityPartner by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }

    // Dialog & Notification States
    var showTermsDialog by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val pronounOptions = listOf("He/Him", "She/Her", "They/Them", "Other")
    val goalOptions = listOf(
        "Deep Work & Coding",
        "Academics & Study",
        "Fitness & Health",
        "Startup & Business",
        "Creative & Writing"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Pure Logo Only (Prominent, High-Resolution, No Box or Container)
        Image(
            painter = painterResource(id = R.drawable.ic_hanky_logo),
            contentDescription = "Hanky Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(116.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Professional Typography for HANKY with Official App Slogan
        Text(
            text = "H A N K Y",
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            color = TextPrimary,
            letterSpacing = 6.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Time to sweat more",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary,
            letterSpacing = 0.5.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Segmented Tab Selector with Clear, High-Contrast Selected Text Colors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(NeoInset)
                .border(BorderStroke(1.2.dp, NeoBorder), RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            val loginTextColor by animateColorAsState(
                targetValue = if (isLoginTab) AccentOrange else TextMuted,
                animationSpec = tween(durationMillis = 200),
                label = "loginTextColor"
            )
            val signupTextColor by animateColorAsState(
                targetValue = if (!isLoginTab) AccentOrange else TextMuted,
                animationSpec = tween(durationMillis = 200),
                label = "signupTextColor"
            )

            // Log In Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .then(
                        if (isLoginTab) {
                            Modifier
                                .background(CardBackground)
                                .border(BorderStroke(1.5.dp, NeoBorder), RoundedCornerShape(11.dp))
                                .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 11.dp)
                        } else {
                            Modifier.background(Color.Transparent)
                        }
                    )
                    .clickable {
                        isLoginTab = true
                        errorMessage = null
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        tint = loginTextColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Log In",
                        fontWeight = if (isLoginTab) FontWeight.ExtraBold else FontWeight.Medium,
                        color = loginTextColor,
                        fontSize = 13.sp
                    )
                }
            }

            // Create Account Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .then(
                        if (!isLoginTab) {
                            Modifier
                                .background(CardBackground)
                                .border(BorderStroke(1.5.dp, NeoBorder), RoundedCornerShape(11.dp))
                                .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 11.dp)
                        } else {
                            Modifier.background(Color.Transparent)
                        }
                    )
                    .clickable {
                        isLoginTab = false
                        errorMessage = null
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = signupTextColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Create Account",
                        fontWeight = if (!isLoginTab) FontWeight.ExtraBold else FontWeight.Medium,
                        color = signupTextColor,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Success message banner (e.g. after password reset)
        if (successMessage != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AccentGreen.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AccentGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = successMessage!!,
                        color = AccentGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Error message card
        if (errorMessage != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AccentRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMessage!!,
                        color = AccentRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Animated Form Container Card with Neo-Brutalism & Fluid Horizontal Slide Transition
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, NeoBorder),
            modifier = Modifier
                .fillMaxWidth()
                .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 4.dp, offsetY = 4.dp, cornerRadius = 22.dp)
        ) {
            AnimatedContent(
                targetState = isLoginTab,
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally(tween(260)) { -it } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(220)) { it } + fadeOut(tween(220)))
                    } else {
                        (slideInHorizontally(tween(260)) { it } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it } + fadeOut(tween(220)))
                    }
                },
                label = "authFormTransition"
            ) { loginMode ->
                if (loginMode) {
                    // ================= LOG IN TAB =================
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Sign in to your account",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Access your streak, commitments, and history.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        OutlinedTextField(
                            value = loginIdentifier,
                            onValueChange = {
                                loginIdentifier = it
                                errorMessage = null
                                successMessage = null
                            },
                            label = { Text("Email or Username") },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = AccentOrange)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = NeoBorder,
                                focusedContainerColor = NeoInset,
                                unfocusedContainerColor = NeoInset,
                                focusedLabelColor = AccentOrange,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = AccentOrange
                            ),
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
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = AccentOrange)
                            },
                            trailingIcon = {
                                IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                    Icon(
                                        if (showLoginPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = NeoBorder,
                                focusedContainerColor = NeoInset,
                                unfocusedContainerColor = NeoInset,
                                focusedLabelColor = AccentOrange,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = AccentOrange
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Forgot Password Link
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    showForgotPasswordDialog = true
                                    errorMessage = null
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Forgot Password?",
                                    color = AccentOrange,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 14.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, NeoBorder),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Log In & Execute", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "By logging in, you accept Hanky's ",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Terms & Policy",
                                color = AccentOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { showTermsDialog = true }
                            )
                        }
                    }
                } else {
                    // ================= CREATE ACCOUNT TAB =================
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Create Hanky Profile",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Lock in your credentials & customize your profile details.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Unique Email
                        OutlinedTextField(
                            value = signupEmail,
                            onValueChange = {
                                signupEmail = it
                                errorMessage = null
                            },
                            label = { Text("Email (Unique)") },
                            leadingIcon = {
                                Icon(Icons.Default.Email, contentDescription = null, tint = AccentOrange)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = NeoBorder,
                                focusedContainerColor = NeoInset,
                                unfocusedContainerColor = NeoInset,
                                focusedLabelColor = AccentOrange,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = AccentOrange
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Unique Username
                        OutlinedTextField(
                            value = signupUsername,
                            onValueChange = {
                                signupUsername = it
                                errorMessage = null
                            },
                            label = { Text("Username (Unique)") },
                            leadingIcon = {
                                Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = AccentOrange)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = NeoBorder,
                                focusedContainerColor = NeoInset,
                                unfocusedContainerColor = NeoInset,
                                focusedLabelColor = AccentOrange,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = AccentOrange
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Password
                        OutlinedTextField(
                            value = signupPassword,
                            onValueChange = {
                                signupPassword = it
                                errorMessage = null
                            },
                            label = { Text("Password (8+ chars, A-Z, 0-9, symbol)") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = AccentOrange)
                            },
                            trailingIcon = {
                                IconButton(onClick = { showSignupPassword = !showSignupPassword }) {
                                    Icon(
                                        if (showSignupPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (showSignupPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = NeoBorder,
                                focusedContainerColor = NeoInset,
                                unfocusedContainerColor = NeoInset,
                                focusedLabelColor = AccentOrange,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = AccentOrange
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        PasswordStrengthIndicator(password = signupPassword, modifier = Modifier.padding(top = 8.dp))

                        Spacer(modifier = Modifier.height(14.dp))

                        // Pronouns & Age Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Age
                            OutlinedTextField(
                                value = signupAgeText,
                                onValueChange = { signupAgeText = it },
                                label = { Text("Age") },
                                leadingIcon = {
                                    Icon(Icons.Default.Cake, contentDescription = null, tint = AccentOrange)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = AccentOrange,
                                    unfocusedBorderColor = NeoBorder,
                                    focusedContainerColor = NeoInset,
                                    unfocusedContainerColor = NeoInset,
                                    focusedLabelColor = AccentOrange,
                                    unfocusedLabelColor = TextSecondary,
                                    cursorColor = AccentOrange
                                ),
                                modifier = Modifier.weight(0.4f)
                            )

                            // Pronouns selection
                            Column(modifier = Modifier.weight(0.6f)) {
                                Text("Pronouns", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    pronounOptions.forEach { pronoun ->
                                        val isSelected = signupPronouns == pronoun
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) AccentOrange else NeoInset)
                                                .border(BorderStroke(1.dp, if (isSelected) AccentOrange else NeoBorder), RoundedCornerShape(8.dp))
                                                .clickable { signupPronouns = pronoun }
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

                        Spacer(modifier = Modifier.height(14.dp))

                        // Primary Focus Goal
                        Text("Primary Focus Domain", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            goalOptions.forEach { goal ->
                                val isSelected = signupPrimaryGoal == goal
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AccentBlue else NeoInset)
                                        .border(BorderStroke(1.dp, if (isSelected) AccentBlue else NeoBorder), RoundedCornerShape(8.dp))
                                        .clickable { signupPrimaryGoal = goal }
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

                        // Accountability Partner (Optional)
                        OutlinedTextField(
                            value = signupAccountabilityPartner,
                            onValueChange = { signupAccountabilityPartner = it },
                            label = { Text("Accountability Partner Email (Optional)") },
                            leadingIcon = {
                                Icon(Icons.Default.Security, contentDescription = null, tint = AccentOrange)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = NeoBorder,
                                focusedContainerColor = NeoInset,
                                unfocusedContainerColor = NeoInset,
                                focusedLabelColor = AccentOrange,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = AccentOrange
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Terms & Accountability Policy Agreement Checkbox
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { acceptedTerms = !acceptedTerms }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = acceptedTerms,
                                onCheckedChange = { acceptedTerms = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = AccentOrange,
                                    uncheckedColor = TextSecondary,
                                    checkmarkColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "I accept Hanky's ",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Terms & Accountability Policy",
                                color = AccentOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { showTermsDialog = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                if (!acceptedTerms) {
                                    errorMessage = "You must accept the Terms & Accountability Policy to register."
                                    return@Button
                                }
                                val passValidation = SecurityUtils.validatePassword(signupPassword)
                                if (!passValidation.isValid) {
                                    errorMessage = "Password must be at least 8 characters with uppercase, lowercase, number, and special symbol."
                                    return@Button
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 14.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, NeoBorder),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Create Account & Lock In", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Guest / Demo Start Button (Styled with Neo-Brutalist pill)
        OutlinedButton(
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
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .neoBrutalShadow(shadowColor = NeoShadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 14.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, NeoBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SurfaceDark,
                contentColor = AccentOrange
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = AccentOrange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Quick Start as Focus Master (Demo / Offline)",
                    color = AccentOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Forgot Password Dialog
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

    // Terms & Policy Dialog
    if (showTermsDialog) {
        TermsAndPolicyDialog(
            onDismiss = { showTermsDialog = false }
        )
    }
}
