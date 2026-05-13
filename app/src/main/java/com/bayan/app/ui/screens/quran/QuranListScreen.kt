package com.bayan.app.ui.screens.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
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
import com.bayan.app.data.model.SurahInfo
import com.bayan.app.ui.theme.*

@Composable
fun QuranListScreen(
    onSurahClick: (Int) -> Unit,
    viewModel: QuranViewModel = hiltViewModel(),
) {
    val state by viewModel.listState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadSurahs() }

    Column(Modifier.fillMaxSize().background(Background)) {
        // ── Header ────────────────────────────────────────────────────────
        Column(
            Modifier.fillMaxWidth().background(Background).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Spacer(Modifier.height(48.dp))
            Text(
                "القرآن الكريم",
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Primary,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "١١٤ سورة بالنص العربي الكامل",
                fontFamily = TajawalFamily,
                fontSize = 13.sp,
                color = MutedFg,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::search,
                placeholder = {
                    Text(
                        "...ابحث عن سورة",
                        fontFamily = TajawalFamily,
                        color = MutedFg,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MutedFg) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = BorderColor,
                    focusedContainerColor = CardColor,
                    unfocusedContainerColor = CardColor,
                ),
            )
            Spacer(Modifier.height(4.dp))
        }

        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.error!!, fontFamily = TajawalFamily, color = Destructive)
                    Button(
                        onClick = { viewModel.loadSurahs() },
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    ) { Text("إعادة المحاولة", fontFamily = TajawalFamily, color = PrimaryForeground) }
                }
            }
            else -> LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)) {
                items(state.filtered, key = { it.number }) { surah ->
                    SurahRow(surah = surah, onClick = { onSurahClick(surah.number) })
                    HorizontalDivider(color = BorderColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }
}

@Composable
fun SurahRow(surah: SurahInfo, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Arabic name + English + Meta — FIRST = RIGHT side in RTL
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                surah.name,
                fontFamily = ScheherazadeFamily,
                fontSize = 21.sp,
                lineHeight = 32.sp,
                color = Primary,
                textAlign = TextAlign.Start,
            )
            Text(
                "${surah.englishName} · ${surah.englishNameTranslation}",
                fontFamily = TajawalFamily,
                fontSize = 12.sp,
                color = MutedFg,
                textAlign = TextAlign.Start,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (surah.revelationType == "Meccan") "مكية" else "مدنية",
                    fontFamily = TajawalFamily,
                    fontSize = 11.sp,
                    color = if (surah.revelationType == "Meccan") Accent else MutedFg,
                )
                Text("·", fontFamily = TajawalFamily, fontSize = 11.sp, color = MutedFg)
                Text(
                    "${surah.numberOfAyahs} آية",
                    fontFamily = TajawalFamily,
                    fontSize = 11.sp,
                    color = MutedFg,
                )
            }
        }

        // Number badge — LAST = LEFT side in RTL
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                surah.number.toString(),
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Accent,
            )
        }
    }
}

// Keep SurahCard for any legacy usage but prefer SurahRow
@Composable
fun SurahCard(surah: SurahInfo, onClick: () -> Unit) {
    SurahRow(surah = surah, onClick = onClick)
}
