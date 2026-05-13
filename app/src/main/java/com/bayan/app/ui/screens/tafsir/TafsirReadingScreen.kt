package com.bayan.app.ui.screens.tafsir

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bayan.app.ui.theme.*

@Composable
fun TafsirReadingScreen(
    surahId: Int,
    edition: String,
    onBack: () -> Unit,
    viewModel: TafsirViewModel = hiltViewModel(),
) {
    val state by viewModel.readingState.collectAsStateWithLifecycle()

    DisposableEffect(surahId, edition) {
        viewModel.loadTafsir(surahId, edition)
        onDispose { viewModel.clearReading() }
    }

    if (state.isLoading) {
        Box(Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Accent)
        }
        return
    }

    val surah = state.surah ?: return

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(Modifier.fillMaxSize().background(Background)) {
        // Top bar
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).padding(top = 44.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Primary)
                }
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(surah.name, fontFamily = ScheherazadeFamily, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Primary)
                    Text("${surah.englishName} · ${surah.numberOfAyahs} آية · ${state.editionName}", fontFamily = TajawalFamily, fontSize = 12.sp, color = MutedFg)
                }
            }
        }
        HorizontalDivider(color = BorderColor)

        LazyColumn(contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 40.dp)) {
            if (surahId != 1 && surahId != 9) {
                item(key = "bismillah") {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp)
                            .clip(RoundedCornerShape(12.dp)).background(Primary).padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", fontFamily = ScheherazadeFamily, fontSize = 24.sp, lineHeight = 42.sp, color = PrimaryForeground)
                    }
                }
            }
            items(surah.ayahs, key = { it.numberInSurah }) { ayah ->
                val arabicText = ayah.text.withoutLeadingBismillah(remove = surahId != 1 && surahId != 9 && ayah.numberInSurah == 1)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardColor),
                    border = BorderStroke(1.dp, BorderColor),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Ayah number + Arabic text
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Text(
                                "$arabicText ﴿${ayah.numberInSurah}﴾",
                                fontFamily = ScheherazadeFamily,
                                fontSize = 20.sp,
                                lineHeight = 38.sp,
                                color = Primary,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        HorizontalDivider(color = BorderColor)
                        // Tafsir
                        val tafsirText = state.tafsirMap[ayah.numberInSurah]
                        if (!tafsirText.isNullOrBlank()) {
                            Text(
                                tafsirText,
                                fontFamily = TajawalFamily,
                                fontSize = 14.sp,
                                lineHeight = 24.sp,
                                color = MutedFg,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

private fun String.withoutLeadingBismillah(remove: Boolean): String {
    if (!remove) return this
    val match = Regex("^\\s*ب\\S*\\s+[ٱا]لل\\S*\\s+[ٱا]لر\\S*\\s+[ٱا]لر\\S*\\s*").find(this)
    return match?.let { removeRange(it.range).trimStart() } ?: this
}
