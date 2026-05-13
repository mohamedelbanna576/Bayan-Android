package com.bayan.app.ui.screens.adhkar

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ModeNight
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bayan.app.data.model.Dhikr
import com.bayan.app.ui.theme.*

enum class AdhkarCategory(
    val label: String,
    val icon: ImageVector,
) {
    MORNING("أذكار الصباح", Icons.Default.LightMode),
    EVENING("أذكار المساء", Icons.Default.ModeNight),
    PRAYER("أذكار الصلاة", Icons.Default.SelfImprovement),
}

@Composable
fun AdhkarScreen() {
    var category by rememberSaveable { mutableStateOf(AdhkarCategory.MORNING) }
    // Counts are stored as a flat "id=count,id=count,..." string so rememberSaveable
    // can survive process death. Each Dhikr has a unique global id across categories,
    // so switching category no longer wipes progress.
    var countsEncoded by rememberSaveable { mutableStateOf("") }
    val counts = remember(countsEncoded) {
        mutableStateMapOf<Int, Int>().apply {
            if (countsEncoded.isNotBlank()) {
                countsEncoded.split(",").forEach { pair ->
                    val eq = pair.indexOf('=')
                    if (eq > 0) {
                        val id = pair.substring(0, eq).toIntOrNull()
                        val cnt = pair.substring(eq + 1).toIntOrNull()
                        if (id != null && cnt != null) put(id, cnt)
                    }
                }
            }
        }
    }
    fun persistCounts() {
        countsEncoded = counts.entries.joinToString(",") { "${it.key}=${it.value}" }
    }
    val context = LocalContext.current

    val adhkar = when (category) {
        AdhkarCategory.MORNING -> MORNING_ADHKAR
        AdhkarCategory.EVENING -> EVENING_ADHKAR
        AdhkarCategory.PRAYER  -> PRAYER_ADHKAR
    }
    val totalDone = adhkar.count { (counts[it.id] ?: 0) >= it.repeatCount }

    Column(Modifier.fillMaxSize().background(Background)) {
        Spacer(Modifier.height(44.dp))

        // ── Header ────────────────────────────────────────────────────────
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                "الأذكار",
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 30.sp,
                color      = Primary,
                textAlign  = TextAlign.Right,
                modifier   = Modifier.fillMaxWidth(),
            )
            Text(
                "الأدعية اليومية",
                fontFamily = TajawalFamily,
                fontSize   = 13.sp,
                color      = MutedFg,
                textAlign  = TextAlign.Right,
                modifier   = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(14.dp))

        // ── Category tabs — 3 equal pills with icons ───────────────────
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdhkarCategory.entries.forEach { cat ->
                val sel = category == cat
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (sel) Primary else CardColor)
                        .border(1.dp, if (sel) Primary else BorderColor, RoundedCornerShape(22.dp))
                        .clickable { category = cat }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            cat.label,
                            fontFamily = TajawalFamily,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            fontSize   = 11.sp,
                            color      = if (sel) PrimaryForeground else Primary,
                            textAlign  = TextAlign.Center,
                        )
                        Icon(
                            cat.icon,
                            contentDescription = null,
                            tint     = if (sel) Accent else MutedFg,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ── Progress row ──────────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "إعادة تعيين",
                fontFamily = TajawalFamily,
                fontSize   = 13.sp,
                color      = MutedFg,
                modifier   = Modifier.clickable {
                    // Only reset the counts for the currently-visible category.
                    adhkar.forEach { counts.remove(it.id) }
                    persistCounts()
                },
            )
            Text(
                "$totalDone / ${adhkar.size}",
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 14.sp,
                color      = Primary,
            )
        }

        Spacer(Modifier.height(10.dp))

        // ── Dhikr list ────────────────────────────────────────────────────
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(adhkar, key = { _, d -> d.id }) { index, dhikr ->
                val count = counts[dhikr.id] ?: 0
                val done  = count >= dhikr.repeatCount
                DhikrCard(
                    dhikr       = dhikr,
                    index       = index,
                    count       = count,
                    done        = done,
                    onIncrement = {
                        if (!done) {
                            counts[dhikr.id] = count + 1
                            persistCounts()
                            vibrate(context)
                        }
                    },
                    onReset = {
                        counts[dhikr.id] = 0
                        persistCounts()
                    },
                )
            }
        }
    }
}

@Composable
fun DhikrCard(
    dhikr: Dhikr,
    index: Int,
    count: Int,
    done: Boolean,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(16.dp),
        colors   = CardDefaults.cardColors(containerColor = CardColor),
        border   = BorderStroke(1.dp, if (done) Accent else BorderColor),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {

            // Number badge — top right
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                Box(
                    Modifier
                        .size(width = 28.dp, height = 24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (index + 1).toString(),
                        fontFamily = TajawalFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 12.sp,
                        color      = Accent,
                    )
                }
            }

            // Arabic text
            Text(
                dhikr.arabic,
                fontFamily  = ScheherazadeFamily,
                fontSize    = 23.sp,
                lineHeight  = 42.sp,
                color       = Primary,
                textAlign   = TextAlign.Start,
                modifier    = Modifier.fillMaxWidth(),
            )

            // Translation
            if (dhikr.translation.isNotBlank()) {
                Text(
                    dhikr.translation,
                    fontFamily = TajawalFamily,
                    fontSize   = 13.sp,
                    color      = MutedFg,
                    lineHeight = 20.sp,
                )
            }

            // Source reference in muted
            if (dhikr.virtue.isNotBlank()) {
                Text(
                    dhikr.virtue,
                    fontFamily = TajawalFamily,
                    fontSize   = 12.sp,
                    color      = MutedFg,
                    textAlign  = TextAlign.Start,
                    modifier   = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider(color = BorderColor, thickness = 0.5.dp)

            // Footer: reset | counter pill
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically,
            ) {
                Text(
                    "إعادة تعيين",
                    fontFamily = TajawalFamily,
                    fontSize   = 12.sp,
                    color      = MutedFg,
                    modifier   = Modifier.clickable(onClick = onReset),
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (done) Accent else Secondary)
                        .border(1.dp, if (done) Accent else BorderColor, RoundedCornerShape(20.dp))
                        .clickable(enabled = !done, onClick = onIncrement)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$count / ${dhikr.repeatCount}",
                        fontFamily = TajawalFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 14.sp,
                        color      = if (done) Primary else MutedFg,
                    )
                }
            }
        }
    }
}

private fun vibrate(context: Context) {
    val ms = 30L
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
            .vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
