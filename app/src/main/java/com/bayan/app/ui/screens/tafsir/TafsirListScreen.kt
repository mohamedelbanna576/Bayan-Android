package com.bayan.app.ui.screens.tafsir

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bayan.app.data.model.SurahInfo
import com.bayan.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirListScreen(
    onSurahClick: (Int, String) -> Unit,
    viewModel: TafsirViewModel = hiltViewModel(),
) {
    val state by viewModel.listState.collectAsStateWithLifecycle()
    var showEditionSheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.loadSurahs() }

    Column(Modifier.fillMaxSize().background(Background)) {
        Column(
            Modifier.fillMaxWidth().background(Background).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Spacer(Modifier.height(48.dp))
            Text(
                "تفسير القرآن الكريم",
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Primary,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "تفسيرات مفضلة من علماء مشهورين",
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
                leadingIcon = { Icon(Icons.Default.Search, null, tint = MutedFg) },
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
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showEditionSheet = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isEditionsLoading && state.editions.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderColor),
            ) {
                Icon(Icons.Default.KeyboardArrowDown, null, tint = MutedFg)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.isEditionsLoading) "جاري تحميل التفاسير" else state.selectedEdition?.name ?: "اختر التفسير",
                    fontFamily = TajawalFamily,
                    color = Primary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                )
            }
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
                    TafsirSurahRow(surah = surah, onClick = { state.selectedEdition?.let { onSurahClick(surah.number, it.identifier) } })
                    HorizontalDivider(color = BorderColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }

    if (showEditionSheet) {
        ModalBottomSheet(onDismissRequest = { showEditionSheet = false }, containerColor = Background) {
            Text("اختر التفسير", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Primary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), textAlign = TextAlign.Center)
            state.editions.forEach { edition ->
                val selected = state.selectedEdition?.identifier == edition.identifier
                Row(
                    Modifier.fillMaxWidth().clickable { viewModel.selectEdition(edition); showEditionSheet = false }
                        .background(if (selected) Primary else Background).padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(edition.englishName, fontFamily = TajawalFamily, fontSize = 12.sp, color = if (selected) PrimaryForeground.copy(alpha = 0.7f) else MutedFg)
                    Text(edition.name, fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (selected) PrimaryForeground else Primary)
                }
                HorizontalDivider(color = BorderColor)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun TafsirSurahRow(surah: SurahInfo, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Arabic name + English — FIRST = RIGHT side in RTL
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
        }

        // Number + Ayah count — LAST = LEFT side in RTL
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                surah.number.toString(),
                fontFamily = TajawalFamily,
                fontSize = 14.sp,
                color = MutedFg,
                modifier = Modifier.width(32.dp),
                textAlign = TextAlign.Center,
            )
            Text(
                "${surah.numberOfAyahs} آية",
                fontFamily = TajawalFamily,
                fontSize = 11.sp,
                color = MutedFg,
                modifier = Modifier.width(44.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
