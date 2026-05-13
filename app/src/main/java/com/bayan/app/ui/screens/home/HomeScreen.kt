package com.bayan.app.ui.screens.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bayan.app.data.model.PrayerEntry
import com.bayan.app.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.util.Calendar

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locPermission = rememberPermissionState(android.Manifest.permission.ACCESS_FINE_LOCATION)

    // Track the current day-of-year so the prayer times auto-refresh after midnight
    // if the user keeps the app open overnight.
    val today = Calendar.getInstance()
    val dayKey = today.get(Calendar.YEAR) * 1000 + today.get(Calendar.DAY_OF_YEAR)

    LaunchedEffect(locPermission.status.isGranted, dayKey) {
        if (locPermission.status.isGranted) {
            viewModel.loadPrayers()
        } else {
            viewModel.showLocationPermissionRequired()
        }
    }

    LaunchedEffect(Unit) {
        if (!locPermission.status.isGranted) {
            locPermission.launchPermissionRequest()
        }
    }

    val verse = VERSES_OF_DAY[dayKey % VERSES_OF_DAY.size]
    val nextPrayer = state.prayers.firstOrNull { it.isNext }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        // ── Top bar ───────────────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth().padding(top = 48.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardColor)
                    .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = Primary, modifier = Modifier.size(20.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "بيان",
                    fontFamily    = TajawalFamily,
                    fontWeight    = FontWeight.Bold,
                    fontSize      = 34.sp,
                    color         = Primary,
                    letterSpacing = 2.sp,
                )
            }

            Spacer(Modifier.size(40.dp))
        }

        // ── Date section ─────────────────────────────────────────────────
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                state.gregorianDate.ifEmpty { "..." },
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 20.sp,
                color      = Primary,
                textAlign  = TextAlign.Right,
                modifier   = Modifier.fillMaxWidth(),
            )
            Text(
                state.hijriDate.ifEmpty { "..." },
                fontFamily = TajawalFamily,
                fontSize   = 14.sp,
                color      = MutedFg,
                textAlign  = TextAlign.Right,
                modifier   = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(16.dp))

        // ── Next prayer card + Prayed counter ─────────────────────────────
        when {
            state.isLoading -> Box(
                Modifier.fillMaxWidth().height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = Accent, strokeWidth = 2.dp)
            }
            state.error != null -> Text(
                state.error!!,
                fontFamily = TajawalFamily,
                color      = Destructive,
                modifier   = Modifier.padding(8.dp),
            )
            else -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // ── Next prayer card ──
                    Card(
                        modifier = Modifier.weight(1.5f),
                        shape    = RoundedCornerShape(18.dp),
                        colors   = CardDefaults.cardColors(containerColor = Primary),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(20.dp),
                        ) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Accent)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    "التالية",
                                    fontFamily = TajawalFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize   = 11.sp,
                                    color      = Primary,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                nextPrayer?.arabicName ?: "",
                                fontFamily = TajawalFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize   = 16.sp,
                                color      = PrimaryForeground,
                            )
                            Text(
                                nextPrayer?.time ?: "",
                                fontFamily = TajawalFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize   = 32.sp,
                                color      = PrimaryForeground,
                            )
                            Spacer(Modifier.height(8.dp))
                            if (state.nextPrayerCountdown.isNotEmpty()) {
                                Text(
                                    state.nextPrayerCountdown,
                                    fontFamily = TajawalFamily,
                                    fontSize   = 13.sp,
                                    color      = Accent,
                                )
                            }
                        }
                    }

                    // ── Prayed counter card ──
                    Card(
                        modifier = Modifier.weight(1f),
                        shape    = RoundedCornerShape(18.dp),
                        colors   = CardDefaults.cardColors(containerColor = CardColor),
                        border   = BorderStroke(1.dp, BorderColor),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .border(3.dp, Accent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "✓",
                                    fontSize = 20.sp,
                                    color    = Accent,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "${state.prayedCount}/5",
                                fontFamily = TajawalFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize   = 24.sp,
                                color      = Primary,
                            )
                            Text(
                                "صُلِّيت",
                                fontFamily = TajawalFamily,
                                fontSize   = 13.sp,
                                color      = MutedFg,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── Imsak & Sunrise info bar ──
                if (state.imsak.isNotEmpty() || state.sunrise.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(12.dp),
                        colors   = CardDefaults.cardColors(containerColor = CardColor),
                        border   = BorderStroke(1.dp, BorderColor),
                    ) {
                        Text(
                            "الإمساك ${state.imsak}  |  الشروق ${state.sunrise}",
                            modifier   = Modifier.padding(12.dp).fillMaxWidth(),
                            textAlign  = TextAlign.Center,
                            fontFamily = TajawalFamily,
                            fontSize   = 13.sp,
                            color      = MutedFg,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // ── Prayer times header ──
                Text(
                    "مواقيت الصلاة",
                    fontFamily = TajawalFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 20.sp,
                    color      = Primary,
                    textAlign  = TextAlign.Right,
                    modifier   = Modifier.fillMaxWidth(),
                )
                Text(
                    state.cityName,
                    fontFamily = TajawalFamily,
                    fontSize   = 12.sp,
                    color      = MutedFg,
                    textAlign  = TextAlign.Right,
                    modifier   = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(10.dp))

                // ── Prayer list ──
                state.prayers.forEach { prayer ->
                    PrayerTimeRow(
                        prayer    = prayer,
                        countdown = if (prayer.isNext) state.nextPrayerCountdown else null,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // ── Verse of the day ──────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape    = RoundedCornerShape(18.dp),
            colors   = CardDefaults.cardColors(containerColor = Primary),
        ) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "آية اليوم",
                    fontFamily    = TajawalFamily,
                    fontSize      = 12.sp,
                    color         = Accent,
                    letterSpacing = 1.sp,
                )
                Text(
                    verse.first,
                    fontFamily = ScheherazadeFamily,
                    fontSize   = 24.sp,
                    lineHeight = 46.sp,
                    color      = PrimaryForeground,
                    textAlign  = TextAlign.Center,
                )
                HorizontalDivider(Modifier.width(40.dp), color = Accent.copy(alpha = 0.4f))
                Text(
                    verse.second,
                    fontFamily = TajawalFamily,
                    fontSize   = 13.sp,
                    color      = PrimaryForeground.copy(alpha = 0.75f),
                    textAlign  = TextAlign.Center,
                    lineHeight = 22.sp,
                )
                Text(
                    verse.third,
                    fontFamily = TajawalFamily,
                    fontSize   = 11.sp,
                    color      = Accent,
                    textAlign  = TextAlign.Center,
                    modifier   = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(100.dp))
    }
}

@Composable
fun PrayerTimeRow(prayer: PrayerEntry, countdown: String?) {
    val isNext = prayer.isNext
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(14.dp),
        colors   = CardDefaults.cardColors(
            containerColor = if (isNext) Primary.copy(alpha = 0.08f) else CardColor,
        ),
        border = if (isNext) BorderStroke(1.5.dp, Accent) else BorderStroke(1.dp, BorderColor),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Time (appears on left in LTR)
            Text(
                prayer.time,
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 16.sp,
                color      = if (isNext) Primary else MutedFg,
            )

            // Countdown badge (only for next prayer)
            if (countdown != null && countdown.isNotEmpty()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Accent.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        countdown,
                        fontFamily = TajawalFamily,
                        fontSize   = 11.sp,
                        color      = Accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Prayer name (appears on right in LTR)
            Text(
                prayer.arabicName,
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 16.sp,
                color      = Primary,
            )
        }
    }
}
