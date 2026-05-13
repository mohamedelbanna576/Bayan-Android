package com.bayan.app.ui.screens.splash

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bayan.app.R
import com.bayan.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val alpha  = remember { Animatable(0f) }
    val slideY = remember { Animatable(28f) }
    val scale  = remember { Animatable(0.86f) }
    val pulse by rememberInfiniteTransition(label = "splashPulse").animateFloat(
        initialValue = 0.98f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "splashPulseScale",
    )

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(700, easing = EaseOut))
        delay(1500)
        alpha.animateTo(0f, animationSpec = tween(300, easing = EaseIn))
        onFinished()
    }

    LaunchedEffect(Unit) {
        launch {
            slideY.animateTo(0f, animationSpec = tween(700, easing = EaseOut))
        }
        launch {
            scale.animateTo(1f, animationSpec = tween(700, easing = EaseOut))
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .alpha(alpha.value)
                .graphicsLayer {
                    translationY = slideY.value.dp.toPx()
                    scaleX = scale.value
                    scaleY = scale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // ── Logo icon ─────────────────────────────────────────────────
            Box(
                Modifier
                    .size(118.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "بيان",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }

            Spacer(Modifier.height(14.dp))

            // ── App name ──────────────────────────────────────────────────
            Text(
                "بيان",
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 46.sp,
                color      = Primary,
                letterSpacing = 1.sp,
            )

            Text(
                "رفيقك الإسلامي الرقمي",
                fontFamily = TajawalFamily,
                fontSize   = 12.sp,
                color      = MutedFg,
            )
        }
    }
}
