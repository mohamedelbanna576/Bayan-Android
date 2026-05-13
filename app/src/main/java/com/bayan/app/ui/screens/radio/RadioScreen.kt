package com.bayan.app.ui.screens.radio

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.bayan.app.data.model.RadioStation
import com.bayan.app.ui.theme.*

@Composable
fun RadioScreen(viewModel: RadioViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(Background)) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(44.dp))

            // ── Header ────────────────────────────────────────────────────
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    "إذاعة القرآن الكريم",
                    fontFamily = TajawalFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 30.sp,
                    color      = Primary,
                    textAlign  = TextAlign.Right,
                    modifier   = Modifier.fillMaxWidth(),
                )
                Text(
                    "تلاوات قرآنية مباشرة من قراء مشهورين",
                    fontFamily = TajawalFamily,
                    fontSize   = 13.sp,
                    color      = MutedFg,
                    textAlign  = TextAlign.Right,
                    modifier   = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::search,
                    placeholder = {
                        Text(
                            "...ابحث عن محطة",
                            fontFamily = TajawalFamily,
                            color = MutedFg,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MutedFg) },
                    modifier    = Modifier.fillMaxWidth().height(58.dp),
                    shape       = RoundedCornerShape(14.dp),
                    singleLine  = true,
                    colors      = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = Accent,
                        unfocusedBorderColor = BorderColor,
                        focusedContainerColor   = CardColor,
                        unfocusedContainerColor = CardColor,
                    ),
                )
                Spacer(Modifier.height(8.dp))
            }

            // ── Station list ──────────────────────────────────────────────
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    when {
                        state.isListLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Accent)
                        }
                        state.error != null -> Text(
                            state.error.orEmpty(),
                            fontFamily = TajawalFamily,
                            color = Destructive,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                        )
                        state.filtered.isEmpty() -> Text(
                            "لا توجد إذاعات مطابقة",
                            fontFamily = TajawalFamily,
                            color = MutedFg,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                        )
                    }
                }
                items(state.filtered, key = { "${it.id}-${it.url}" }) { station ->
                    val isCurrent = state.currentStation?.id == station.id
                    val isPlaying = isCurrent && state.isPlaying
                    val isLoading = isCurrent && state.isLoading
                    RadioStationRow(
                        station   = station,
                        isCurrent = isCurrent,
                        isPlaying = isPlaying,
                        isLoading = isLoading,
                        onClick   = {
                            when {
                                state.isLoading -> Unit
                                !isCurrent      -> viewModel.play(station)
                                state.isPlaying -> viewModel.pause()
                                else            -> viewModel.resume()
                            }
                        },
                    )
                    HorizontalDivider(
                        color     = BorderColor.copy(alpha = 0.7f),
                        thickness = 0.5.dp,
                        modifier  = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }

        // The mini-player is now rendered globally from BayanNavHost so it
        // remains visible while navigating between all screens.
    }
}

@Composable
fun RadioStationRow(
    station: RadioStation,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Station name — FIRST = RIGHT side in RTL
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                station.name,
                fontFamily  = TajawalFamily,
                fontWeight  = FontWeight.Bold,
                fontSize    = 15.sp,
                color       = Primary,
                textAlign   = TextAlign.Start,
                lineHeight  = 22.sp,
            )
            if (isPlaying) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("بث مباشر", fontFamily = TajawalFamily, fontSize = 11.sp, color = Accent)
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Accent))
                }
            }
        }

        // Play/pause circle button — LAST = LEFT side in RTL
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = if (isCurrent) Accent else BorderColor,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isLoading -> CircularProgressIndicator(
                    Modifier.size(20.dp),
                    color       = Accent,
                    strokeWidth = 2.dp,
                )
                isPlaying -> Icon(
                    Icons.Default.Pause,
                    contentDescription = "إيقاف مؤقت",
                    tint     = Accent,
                    modifier = Modifier.size(20.dp),
                )
                else -> Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "تشغيل",
                    tint     = if (isCurrent) Accent else MutedFg,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun RadioMiniPlayer(
    stationName: String,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Primary)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(Accent))
        Column(Modifier.weight(1f)) {
            Text("الإذاعة", fontFamily = TajawalFamily, fontSize = 11.sp, color = Accent)
            Text(
                stationName,
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 13.sp,
                color      = PrimaryForeground,
                maxLines   = 1,
            )
        }
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Accent, strokeWidth = 2.dp)
        } else {
            IconButton(onClick = onPauseResume, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint     = Accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        IconButton(onClick = onStop, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.StopCircle, null, tint = MutedFg.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
        }
    }
}
