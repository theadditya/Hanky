package com.theadditya.hanky.ui.screens.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.R
import com.theadditya.hanky.ui.theme.AccentOrange
import com.theadditya.hanky.ui.theme.DarkBackground
import com.theadditya.hanky.ui.theme.TextPrimary
import com.theadditya.hanky.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Modern startup launch screen displaying the 3D logo in center with theme-reactive breathing animation
 * and clean typography at the bottom.
 */
@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    // Hold splash for ~1.4s then smoothly proceed
    LaunchedEffect(Unit) {
        delay(1400L)
        onSplashFinished()
    }

    // Dynamic theme-adaptive breathing ambient aura animation
    val infiniteTransition = rememberInfiniteTransition(label = "splashAura")
    val auraScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraScale"
    )
    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Center: App 3D Logo with Theme-Reactive Ambient Aura
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            // Theme-reactive ambient aura that dynamically shifts with the active color palette
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .scale(auraScale)
                    .clip(CircleShape)
                    .background(AccentOrange.copy(alpha = auraAlpha))
            )

            // Crisp 3D Shape Logo
            Image(
                painter = painterResource(id = R.drawable.ic_hanky_logo),
                contentDescription = "Hanky Logo",
                modifier = Modifier.size(92.dp)
            )
        }

        // Bottom: Modern, Standard App Typography (harmonious with every theme & mode)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp)
        ) {
            Text(
                text = "HANKY",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = 6.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Time to sweat more",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
                color = TextSecondary
            )
        }
    }
}
