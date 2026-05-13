package com.bayan.app.ui.screens.tasbeeh

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bayan.app.ui.theme.*
import kotlinx.coroutines.launch

private data class TasbeehPhrase(
    val arabic: String,
    val transliteration: String,
    val defaultTarget: Int,
)

private val PHRASES = listOf(
    TasbeehPhrase("سُبْحَانَ اللَّهِ",          "SubhanAllah",       33),
    TasbeehPhrase("الْحَمْدُ لِلَّهِ",           "Alhamdulillah",     33),
    TasbeehPhrase("اللَّهُ أَكْبَرُ",            "Allahu Akbar",      34),
    TasbeehPhrase("لَا إِلَهَ إِلَّا اللَّهُ",  "La ilaha illallah", 100),
)

private val TARGETS = listOf(33, 34, 100, 500)

@Composable
fun TasbeehScreen() {
    var count      by rememberSaveable { mutableIntStateOf(0) }
    var cycles     by rememberSaveable { mutableIntStateOf(0) }
    var total      by rememberSaveable { mutableIntStateOf(0) }
    var phraseIdx  by rememberSaveable { mutableIntStateOf(0) }
    var targetIdx  by rememberSaveable { mutableIntStateOf(0) }
    val context    = LocalContext.current
    val scope      = rememberCoroutineScope()
    val scale      = remember { Animatable(1f) }

    val phrase = PHRASES[phraseIdx]
    val target = TARGETS[targetIdx]

    fun onTap() {
        val next = count + 1
        total++
        vibrate(context, light = true)
        scope.launch {
            scale.animateTo(0.92f, tween(60))
            scale.animateTo(1f, tween(80))
        }
        if (next >= target) {
            cycles++
            count = 0
            vibrate(context, light = false)
        } else {
            count = next
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))

        // ── Header ────────────────────────────────────────────────────────
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.End) {
            Text("المسبحة الإلكترونية", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Primary, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
            Text("عداد رقمي", fontFamily = TajawalFamily, fontSize = 13.sp, color = MutedFg, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(16.dp))

        // ── Phrase selector ───────────────────────────────────────────────
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            Text(
                "اختر الذكر",
                fontFamily = TajawalFamily,
                fontSize = 13.sp,
                color = MutedFg,
                textAlign = TextAlign.Right,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth(),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PHRASES.forEachIndexed { i, p ->
                    val sel = phraseIdx == i
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Primary else CardColor)
                            .border(1.dp, if (sel) Primary else BorderColor, RoundedCornerShape(10.dp))
                            .clickable { phraseIdx = i; count = 0; cycles = 0 }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            p.arabic,
                            fontFamily = TajawalFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (sel) PrimaryForeground else Primary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ── Large Arabic phrase ───────────────────────────────────────────
        Text(
            phrase.arabic,
            fontFamily = ScheherazadeFamily,
            fontSize = 34.sp,
            lineHeight = 52.sp,
            color = Primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
        Text(
            phrase.transliteration,
            fontFamily = TajawalFamily,
            fontSize = 14.sp,
            color = MutedFg,
        )

        Spacer(Modifier.height(20.dp))

        // ── Big circle tap button + reset ────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Tap circle
            Box(
                Modifier
                    .size(190.dp)
                    .scale(scale.value)
                    .clip(CircleShape)
                    .background(Primary)
                    .clickable { onTap() },
                contentAlignment = Alignment.Center,
            ) {
                // Decorative inner ring
                Box(
                    Modifier
                        .size(168.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Accent.copy(alpha = 0.25f), CircleShape),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        targetState = count,
                        transitionSpec = {
                            slideInVertically { -it } + fadeIn() togetherWith
                            slideOutVertically { it } + fadeOut()
                        },
                        label = "count",
                    ) { c ->
                        Text(
                            c.toString(),
                            fontFamily = TajawalFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 56.sp,
                            color = PrimaryForeground,
                        )
                    }
                    Text(
                        "$count / $target",
                        fontFamily = TajawalFamily,
                        fontSize = 13.sp,
                        color = Accent,
                    )
                    Text(
                        "اضغط هنا",
                        fontFamily = TajawalFamily,
                        fontSize = 11.sp,
                        color = PrimaryForeground.copy(alpha = 0.5f),
                    )
                }
            }

            // Reset button — to the right
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CardColor)
                    .border(1.dp, BorderColor, CircleShape)
                    .clickable { count = 0; cycles = 0; total = 0 },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "إعادة", tint = MutedFg, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(20.dp))

        // ── Stats row ─────────────────────────────────────────────────────
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatCard(value = total.toString(), label = "المجموع الكلي", modifier = Modifier.weight(1f))
            StatCard(value = cycles.toString(), label = "دورات", modifier = Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))

        // ── Target selector ───────────────────────────────────────────────
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.End) {
            Text("الهدف", fontFamily = TajawalFamily, fontSize = 13.sp, color = MutedFg, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TARGETS.forEachIndexed { i, t ->
                    val sel = targetIdx == i
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Primary else CardColor)
                            .border(1.dp, if (sel) Primary else BorderColor, RoundedCornerShape(10.dp))
                            .clickable { targetIdx = i; count = 0 }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            t.toString(),
                            fontFamily = TajawalFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (sel) PrimaryForeground else Primary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        border = BorderStroke(1.dp, BorderColor),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(value, fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Primary)
            Text(label, fontFamily = TajawalFamily, fontSize = 13.sp, color = MutedFg)
        }
    }
}

private fun vibrate(context: Context, light: Boolean) {
    val ms = if (light) 25L else 80L
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
            .vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
