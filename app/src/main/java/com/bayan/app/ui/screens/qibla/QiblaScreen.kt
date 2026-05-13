package com.bayan.app.ui.screens.qibla

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bayan.app.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun QiblaScreen(
    onBack: () -> Unit = {},
    viewModel: QiblaViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locPermission = rememberPermissionState(android.Manifest.permission.ACCESS_FINE_LOCATION)

    LaunchedEffect(Unit) {
        if (!locPermission.status.isGranted) {
            locPermission.launchPermissionRequest()
        }
    }

    // Smoothly animate the needle angle
    val animatedNeedle by animateFloatAsState(
        targetValue    = state.needleAngle,
        animationSpec  = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label          = "needle",
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(
        Modifier.fillMaxSize().background(Background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))

        // ── Header: title on the LEFT, back arrow on the RIGHT ──────────────
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f).padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text("القبلة", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Primary)
                    Text("اتجاه الكعبة المشرفة", fontFamily = TajawalFamily, fontSize = 13.sp, color = MutedFg)
                }
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Primary)
                }
            }
        }
        Spacer(Modifier.height(32.dp))

        when {
            !locPermission.status.isGranted -> {
                Spacer(Modifier.weight(1f))
                Text("يحتاج التطبيق إلى إذن الموقع لتحديد اتجاه القبلة", fontFamily = TajawalFamily, fontSize = 14.sp, color = MutedFg)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { locPermission.launchPermissionRequest() },
                    colors  = ButtonDefaults.buttonColors(containerColor = Primary),
                ) { Text("منح الإذن", fontFamily = TajawalFamily, color = PrimaryForeground) }
                Spacer(Modifier.weight(1f))
            }

            state.isLoadingLocation -> {
                Spacer(Modifier.weight(1f))
                CircularProgressIndicator(color = Accent, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(16.dp))
                Text("جارٍ تحديد موقعك...", fontFamily = TajawalFamily, fontSize = 14.sp, color = MutedFg)
                Spacer(Modifier.weight(1f))
            }

            state.locationError != null -> {
                Spacer(Modifier.weight(1f))
                Text(state.locationError!!, fontFamily = TajawalFamily, fontSize = 14.sp, color = Destructive)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = viewModel::retry,
                    colors  = ButtonDefaults.buttonColors(containerColor = Primary),
                ) { Text("إعادة المحاولة", fontFamily = TajawalFamily, color = PrimaryForeground) }
                Spacer(Modifier.weight(1f))
            }

            !state.hasSensor -> {
                Spacer(Modifier.weight(1f))
                Text("لا يدعم جهازك البوصلة", fontFamily = TajawalFamily, fontSize = 14.sp, color = Destructive)
                Spacer(Modifier.weight(1f))
            }

            else -> {
                // ── Compass ───────────────────────────────────────────────
                QiblaCompass(
                    needleAngle = animatedNeedle,
                    modifier    = Modifier.size(300.dp),
                )

                Spacer(Modifier.height(32.dp))

                // ── Bearing info ──────────────────────────────────────────
                Row(
                    horizontalArrangement = Arrangement.spacedBy(40.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                ) {
                    InfoBadge(
                        label = "اتجاه القبلة",
                        value = "${state.qiblaBearing.toInt()}°",
                    )
                    InfoBadge(
                        label = "المسافة إلى مكة",
                        value = "${"%,d".format(state.distanceKm)} كم",
                    )
                }

                Spacer(Modifier.height(24.dp))

                // ── Alignment indicator ───────────────────────────────────
                // needleAngle is always in [0f, 360f). Consider aligned when within ±5° of 0/360.
                val aligned = state.needleAngle <= 5f || state.needleAngle >= 355f
                if (aligned) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Accent.copy(alpha = 0.15f))
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    ) {
                        Text("أنت تواجه القبلة", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,
                            fontSize = 14.sp, color = Primary)
                    }
                } else {
                    Text(
                        buildDirectionHint(state.needleAngle),
                        fontFamily = TajawalFamily, fontSize = 13.sp, color = MutedFg,
                    )
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
    }
}

/** Draws the full compass dial + animated Qibla needle. */
@Composable
private fun QiblaCompass(needleAngle: Float, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()

    val borderCol   = BorderColor
    val primaryCol  = Primary
    val cardCol     = CardColor
    val bgCol       = Background
    val accentCol   = Accent
    val mutedFgCol  = MutedFg

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension / 2f * 0.92f

        // ── Outer ring ────────────────────────────────────────────────────
        drawCircle(
            color  = borderCol,
            radius = radius,
            center = Offset(cx, cy),
            style  = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
        )

        // ── Degree ticks ──────────────────────────────────────────────────
        for (deg in 0 until 360 step 10) {
            val rad    = Math.toRadians(deg.toDouble())
            val isMajor = deg % 90 == 0
            val inner  = radius * (if (isMajor) 0.82f else 0.88f)
            val outer  = radius * 0.96f
            val cosA   = cos(rad).toFloat()
            val sinA   = sin(rad).toFloat()
            drawLine(
                color       = if (isMajor) primaryCol.copy(alpha = 0.6f) else borderCol,
                start       = Offset(cx + inner * sinA, cy - inner * cosA),
                end         = Offset(cx + outer * sinA, cy - outer * cosA),
                strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
            )
        }

        // ── Cardinal labels ───────────────────────────────────────────────
        drawCardinals(cx, cy, radius, textMeasurer, primaryCol, mutedFgCol)

        // ── Inner fill ────────────────────────────────────────────────────
        drawCircle(
            brush  = Brush.radialGradient(
                colors = listOf(cardCol, bgCol),
                center = Offset(cx, cy),
                radius = radius * 0.78f,
            ),
            radius = radius * 0.78f,
            center = Offset(cx, cy),
        )

        // ── Qibla needle (rotated by needleAngle) ─────────────────────────
        rotate(degrees = needleAngle, pivot = Offset(cx, cy)) {
            // Golden tip (pointing to Qibla)
            drawLine(
                brush       = Brush.linearGradient(
                    colors  = listOf(accentCol, accentCol.copy(alpha = 0.6f)),
                    start   = Offset(cx, cy - radius * 0.68f),
                    end     = Offset(cx, cy),
                ),
                start       = Offset(cx, cy),
                end         = Offset(cx, cy - radius * 0.68f),
                strokeWidth = 6.dp.toPx(),
                cap         = StrokeCap.Round,
            )
            // Counter tip (grey, pointing away from Qibla)
            drawLine(
                color       = mutedFgCol.copy(alpha = 0.4f),
                start       = Offset(cx, cy),
                end         = Offset(cx, cy + radius * 0.28f),
                strokeWidth = 4.dp.toPx(),
                cap         = StrokeCap.Round,
            )
            // Kaaba symbol at tip (small diamond)
            drawRect(
                color  = accentCol,
                topLeft = Offset(cx - 5.dp.toPx(), cy - radius * 0.68f - 5.dp.toPx()),
                size   = androidx.compose.ui.geometry.Size(10.dp.toPx(), 10.dp.toPx()),
            )
        }

        // ── Centre pivot dot ─────────────────────────────────────────────
        drawCircle(color = primaryCol, radius = 7.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = accentCol,  radius = 4.dp.toPx(), center = Offset(cx, cy))
    }
}

private fun DrawScope.drawCardinals(
    cx: Float, cy: Float, radius: Float,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    primaryCol: Color,
    mutedFgCol: Color,
) {
    val cardinals = listOf(
        0f   to "N",
        90f  to "E",
        180f to "S",
        270f to "W",
    )
    val dist = radius * 0.68f
    cardinals.forEach { (deg, label) ->
        val rad  = Math.toRadians(deg.toDouble())
        val x    = cx + dist * sin(rad).toFloat()
        val y    = cy - dist * cos(rad).toFloat()
        val measured = textMeasurer.measure(
            label,
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize   = if (label == "N") 15.sp else 12.sp,
                color      = if (label == "N") primaryCol else mutedFgCol,
            ),
        )
        drawText(
            textLayoutResult = measured,
            topLeft          = Offset(x - measured.size.width / 2f, y - measured.size.height / 2f),
        )
    }
}

@Composable
private fun InfoBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontFamily = TajawalFamily, fontSize = 11.sp, color = MutedFg)
        Spacer(Modifier.height(4.dp))
        Text(value, fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Primary)
    }
}

private fun buildDirectionHint(angle: Float): String {
    val a = (angle + 360f) % 360f
    return when {
        a < 45f  || a > 315f -> "أدر الجهاز ببطء نحو الأمام"
        a in 45f..135f       -> "أدر الجهاز نحو اليسار"
        a in 135f..225f      -> "أدر الجهاز نحو الخلف"
        else                  -> "أدر الجهاز نحو اليمين"
    }
}
