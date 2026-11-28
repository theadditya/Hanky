package com.theadditya.hanky.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.ui.components.HankyEaseOut
import com.theadditya.hanky.ui.components.HankyThemedLogo
import com.theadditya.hanky.ui.components.hankyAmbientBackground
import com.theadditya.hanky.ui.theme.LocalHankyColors
import com.theadditya.hanky.ui.theme.TextPrimary
import com.theadditya.hanky.ui.theme.TextSecondary
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Clean, understated launch screen featuring the theme-reactive gradient Hanky mark
 * and simple typography.
 */
@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    val entranceProgress = remember { Animatable(0f) }
    val hankyColors = LocalHankyColors.current
    val ambientGlow = remember(hankyColors) {
        val alpha = if (hankyColors.isDark) 0.18f else 0.12f
        Brush.radialGradient(
            colors = listOf(
                hankyColors.primary.copy(alpha = alpha),
                hankyColors.secondary.copy(alpha = alpha * 0.45f),
                Color.Transparent
            )
        )
    }

    LaunchedEffect(Unit) {
        coroutineScope {
            val animJob = launch {
                entranceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = HankyEaseOut)
                )
            }
            val minDelay = async { delay(950L) }
            val hydrate = async {
                withTimeoutOrNull(1500L) {
                    HankyApplication.instance.repository.awaitInitialHydration()
                }
            }
            minDelay.await()
            hydrate.await()
            animJob.join()
        }
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .hankyAmbientBackground()
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(210.dp)
                .clip(CircleShape)
                .background(ambientGlow)
                .graphicsLayer {
                    val p = entranceProgress.value
                    val s = 0.92f + (0.08f * p)
                    scaleX = s
                    scaleY = s
                    alpha = p
                },
            contentAlignment = Alignment.Center
        ) {
            HankyThemedLogo(
                contentDescription = "Hanky Logo",
                showShadow = true,
                useGradient = true,
                modifier = Modifier.size(108.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp)
                .graphicsLayer {
                    alpha = entranceProgress.value
                }
        ) {
            Text(
                text = "Hanky",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                letterSpacing = (-0.4).sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Time to sweat more",
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                color = TextSecondary
            )
        }
    }
}
