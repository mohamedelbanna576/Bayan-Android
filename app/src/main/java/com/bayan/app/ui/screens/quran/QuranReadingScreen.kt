package com.bayan.app.ui.screens.quran

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bayan.app.data.model.AyahData
import com.bayan.app.data.model.RadioStation
import com.bayan.app.service.RadioService
import com.bayan.app.service.RadioServiceState
import com.bayan.app.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class ViewMode(val label: String) { ARABIC("عربي"), BOTH("الاثنان"), ENGLISH("English") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReadingScreen(
    surahId: Int,
    onBack: () -> Unit,
    viewModel: QuranViewModel = hiltViewModel(),
) {
    val state by viewModel.readingState.collectAsStateWithLifecycle()
    val quranFontSizeSp by viewModel.quranFontSizeSp.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var viewMode by remember { mutableStateOf(ViewMode.BOTH) }
    var audioEnabled by remember { mutableStateOf(false) }
    var showReciterSheet by remember { mutableStateOf(false) }
    var playingAyah by remember { mutableIntStateOf(-1) }
    var loadingAyah by remember { mutableIntStateOf(-1) }
    var isPlayingFull by remember { mutableStateOf(false) }
    var fullPlaybackIndex by remember { mutableIntStateOf(0) }
    var lastHandledEndedCount by remember { mutableIntStateOf(0) }
    var radioService by remember { mutableStateOf<RadioService?>(null) }
    var radioState by remember { mutableStateOf(RadioServiceState()) }
    val reciterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(Unit) {
        var bound = false
        var collectJob: Job? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                radioService = (binder as RadioService.RadioBinder).service
                collectJob = scope.launch {
                    radioService?.state?.collect { radioState = it }
                }
                bound = true
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                collectJob?.cancel()
                radioService = null
                bound = false
            }
        }
        val intent = Intent(context, RadioService::class.java)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        onDispose {
            collectJob?.cancel()
            if (bound) context.unbindService(connection)
        }
    }

    DisposableEffect(surahId) {
        viewModel.loadSurah(surahId)
        onDispose {
            viewModel.clearReading()
        }
    }

    fun stopAudio() {
        radioService?.stop()
        playingAyah = -1
        loadingAyah = -1
        isPlayingFull = false
    }

    fun playAyah(ayahNum: Int) {
        val url = state.audioAyahs[ayahNum] ?: return
        val service = radioService ?: return
        val reciter = state.selectedReciter?.name ?: "قارئ القرآن"
        loadingAyah = ayahNum
        ContextCompat.startForegroundService(context, Intent(context, RadioService::class.java))
        service.play(RadioStation(ayahNum, "$reciter - آية $ayahNum", url))
    }

    fun playFullSurah(ayahs: List<AyahData>) {
        val service = radioService ?: return
        val reciter = state.selectedReciter?.name ?: "قارئ القرآن"
        val stations = ayahs.mapNotNull { ayah ->
            state.audioAyahs[ayah.numberInSurah]?.let { url ->
                RadioStation(ayah.numberInSurah, "$reciter - آية ${ayah.numberInSurah}", url)
            }
        }
        if (stations.isNotEmpty()) {
            isPlayingFull = true
            fullPlaybackIndex = 0
            lastHandledEndedCount = radioState.endedCount
            scope.launch { listState.animateScrollToItem(0) }
            ContextCompat.startForegroundService(context, Intent(context, RadioService::class.java))
            service.playPlaylist(stations, 0)
        }
    }

    if (state.isLoading) {
        Box(Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Accent)
        }
        return
    }

    val surah = state.surah ?: return
    val ayahs = surah.ayahs
    val totalAyahs = surah.numberOfAyahs
    val reciterArabicName = state.selectedReciter?.name ?: "اختر القارئ"

    LaunchedEffect(radioState) {
        val currentAudioUrl = radioState.station?.url
        val stationId = radioState.station?.id
        val isAyahAudio = currentAudioUrl != null && state.audioAyahs.containsValue(currentAudioUrl)

        // Update current playing ayah when the service is playing one of our ayah urls.
        if (isAyahAudio && radioState.isPlaying) {
            loadingAyah = -1
            playingAyah = stationId ?: -1
        }

        // In playlist mode, track progress and auto-scroll.
        if (isPlayingFull && stationId != null && stationId != playingAyah) {
            val newIndex = ayahs.indexOfFirst { it.numberInSurah == stationId }
            if (newIndex != -1 && newIndex != fullPlaybackIndex) {
                fullPlaybackIndex = newIndex
                scope.launch { listState.animateScrollToItem(fullPlaybackIndex) }
            }
        }

        // When playback ends (single ayah finished, or playlist reached the end),
        // reset the UI state unconditionally once ExoPlayer reports STATE_ENDED.
        if (radioState.endedCount > lastHandledEndedCount) {
            lastHandledEndedCount = radioState.endedCount
            if (!radioState.isPlaying && !radioState.isLoading) {
                isPlayingFull = false
                playingAyah = -1
                loadingAyah = -1
            }
        }

        // Also reset if the user stopped the player or switched stations to a non-ayah url.
        if (!isAyahAudio && !radioState.isLoading) {
            playingAyah = -1
            loadingAyah = -1
            isPlayingFull = false
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Box(Modifier.fillMaxSize().background(Background)) {
        Column(Modifier.fillMaxSize()) {
            // Top bar
            Column(
                Modifier.fillMaxWidth().background(Background).padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(42.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // Audio toggle (now on right)
                    IconButton(onClick = { audioEnabled = !audioEnabled; if (!audioEnabled) stopAudio() }) {
                        Icon(if (audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "صوت",
                            tint = if (audioEnabled) Accent else MutedFg)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(surah.name, fontFamily = ScheherazadeFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Primary)
                        Text("${surah.englishName} · ${surah.numberOfAyahs} آية", fontFamily = TajawalFamily, fontSize = 12.sp, color = MutedFg)
                    }
                    // Back button (now on left)
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = Primary)
                    }
                }

                // Mode toggle
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    ViewMode.entries.forEach { mode ->
                        val sel = viewMode == mode
                        Box(
                            Modifier.clip(RoundedCornerShape(20.dp))
                                .background(if (sel) Primary else Secondary)
                                .clickable { viewMode = mode }
                                .padding(horizontal = 15.dp, vertical = 7.dp),
                        ) { Text(mode.label, fontFamily = TajawalFamily, fontSize = 12.sp, color = if (sel) PrimaryForeground else MutedFg) }
                        Spacer(Modifier.width(6.dp))
                    }
                }

                if (audioEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Reciter button
                        OutlinedButton(
                            onClick = { showReciterSheet = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, BorderColor),
                            enabled = !state.isRecitersLoading && state.reciters.isNotEmpty(),
                        ) {
                            Text(if (state.isRecitersLoading) "جاري تحميل القراء" else reciterArabicName, fontFamily = TajawalFamily, fontSize = 12.sp, color = Primary)
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MutedFg)
                        }
                        // Play full surah
                        Button(
                            onClick = { if (isPlayingFull) stopAudio() else playFullSurah(ayahs) },
                            shape = RoundedCornerShape(20.dp),
                            enabled = state.audioAyahs.isNotEmpty() && radioService != null,
                            colors = ButtonDefaults.buttonColors(containerColor = if (isPlayingFull) Primary else Accent),
                        ) {
                            Icon(if (isPlayingFull) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null,
                                tint = if (isPlayingFull) Accent else Primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPlayingFull) "إيقاف" else "تشغيل السورة", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                color = if (isPlayingFull) Accent else Primary)
                        }
                    }
                }
                HorizontalDivider(color = BorderColor, modifier = Modifier.padding(top = 8.dp))

            }

            // Ayah list
            LazyColumn(state = listState, contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 124.dp)) {
                if (surahId != 1 && surahId != 9) {
                    item(key = "bismillah") {
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 10.dp)
                                .clip(RoundedCornerShape(14.dp)).background(Primary).padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", fontFamily = ScheherazadeFamily, fontSize = 24.sp, lineHeight = 42.sp, color = PrimaryForeground)
                        }
                    }
                }
                items(ayahs, key = { it.numberInSurah }) { ayah ->
                    val isPlaying = playingAyah == ayah.numberInSurah
                    val isLoading = loadingAyah == ayah.numberInSurah
                    AyahRow(
                        ayah = ayah,
                        arabicText = ayah.text.withoutLeadingBismillah(remove = surahId != 1 && surahId != 9 && ayah.numberInSurah == 1),
                        isPlaying = isPlaying,
                        isLoading = isLoading,
                        audioEnabled = audioEnabled,
                        viewMode = viewMode,
                        englishText = state.englishAyahs[ayah.numberInSurah],
                        quranFontSp = quranFontSizeSp,
                        onPlay = {
                            if (isPlaying) stopAudio()
                            else { stopAudio(); playAyah(ayah.numberInSurah) }
                        },
                    )
                    HorizontalDivider(color = BorderColor.copy(alpha = 0.45f))
                }
            }
        }

        // Now-playing bar
        if (playingAyah != -1) {
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                if (isPlayingFull) {
                    LinearProgressIndicator(
                        progress = { (playingAyah.toFloat()) / totalAyahs },
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = Accent, trackColor = Accent.copy(alpha = 0.2f),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().background(Primary).padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(reciterArabicName, fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrimaryForeground)
                        Text(
                            if (isPlayingFull) "الآية $playingAyah من $totalAyahs" else "آية $playingAyah",
                            fontFamily = TajawalFamily, fontSize = 12.sp, color = Accent,
                        )
                    }
                    IconButton(onClick = ::stopAudio) {
                        Icon(Icons.Default.StopCircle, contentDescription = "إيقاف", tint = Accent, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }

    if (showReciterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReciterSheet = false },
            sheetState = reciterSheetState,
            containerColor = Background,
        ) {
            Text("اختر القارئ (${state.reciters.size})", fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Primary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), textAlign = TextAlign.Center)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f),
                contentPadding = PaddingValues(bottom = 32.dp),
                userScrollEnabled = true,
            ) {
                items(state.reciters, key = { it.identifier }) { reciter ->
                    val sel = state.selectedReciter?.identifier == reciter.identifier
                    Row(
                        Modifier.fillMaxWidth().clickable { viewModel.selectReciter(surahId, reciter); showReciterSheet = false; stopAudio() }
                            .background(if (sel) Primary else Background).padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(reciter.name, fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (sel) PrimaryForeground else Primary)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(reciter.englishName, fontFamily = TajawalFamily, fontSize = 12.sp, color = if (sel) PrimaryForeground.copy(alpha = 0.7f) else MutedFg, textAlign = TextAlign.Left, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        if (sel) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Accent)
                    }
                    HorizontalDivider(color = BorderColor)
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
    }
}

@Composable
fun AyahRow(
    ayah: AyahData,
    arabicText: String,
    isPlaying: Boolean,
    isLoading: Boolean,
    audioEnabled: Boolean,
    viewMode: ViewMode,
    englishText: String?,
    quranFontSp: Int,
    onPlay: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().background(if (isPlaying) Primary.copy(alpha = 0.08f) else Background).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
            if (viewMode == ViewMode.ARABIC || viewMode == ViewMode.BOTH) {
                Text(arabicText, fontFamily = ScheherazadeFamily, fontSize = quranFontSp.sp,
                    lineHeight = (quranFontSp * 2.05).sp, color = Primary, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
            }
            if ((viewMode == ViewMode.ENGLISH || viewMode == ViewMode.BOTH) && !englishText.isNullOrBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(englishText, fontFamily = TajawalFamily, fontSize = 14.sp, lineHeight = 22.sp, color = MutedFg,
                        textAlign = TextAlign.Left, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(if (isPlaying) Primary else Accent), contentAlignment = Alignment.Center) {
                Text(ayah.numberInSurah.toString(), fontFamily = TajawalFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    color = if (isPlaying) Accent else Primary)
            }
            if (audioEnabled) {
                Box(
                    Modifier.size(30.dp).clip(CircleShape).background(if (isPlaying) Primary else Secondary).clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) CircularProgressIndicator(Modifier.size(14.dp), color = Accent, strokeWidth = 1.5.dp)
                    else Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null,
                        tint = if (isPlaying) Accent else MutedFg, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
private fun String.withoutLeadingBismillah(remove: Boolean): String {
    if (!remove) return this
    val match = Regex("^\\s*?\\S*\\s+[??]??\\S*\\s+[??]??\\S*\\s+[??]??\\S*\\s*").find(this)
    return match?.let { removeRange(it.range).trimStart() } ?: this
}
