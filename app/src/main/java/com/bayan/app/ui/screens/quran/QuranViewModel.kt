package com.bayan.app.ui.screens.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bayan.app.data.model.QuranEdition
import com.bayan.app.data.model.AyahData
import com.bayan.app.data.model.SurahDetail
import com.bayan.app.data.model.SurahInfo
import com.bayan.app.data.repository.QuranRepository
import com.bayan.app.data.repository.SettingsRepository
import com.bayan.app.util.normalizeArabicSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuranListState(
    val surahs: List<SurahInfo> = emptyList(),
    val filtered: List<SurahInfo> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = true,
    val error: String? = null,
)

data class QuranReadingState(
    val surah: SurahDetail? = null,
    val englishAyahs: Map<Int, String> = emptyMap(),
    val tafsirAyahs: Map<Int, String> = emptyMap(),
    val reciters: List<QuranEdition> = emptyList(),
    val audioAyahs: Map<Int, String> = emptyMap(),
    val selectedReciter: QuranEdition? = null,
    val isLoading: Boolean = true,
    val isRecitersLoading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class QuranViewModel @Inject constructor(
    private val repository: QuranRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    // ── List ─────────────────────────────────────────────────────────────

    private val _listState = MutableStateFlow(QuranListState())
    val listState: StateFlow<QuranListState> = _listState.asStateFlow()

    fun loadSurahs() {
        if (_listState.value.surahs.isNotEmpty()) return
        viewModelScope.launch {
            _listState.update { it.copy(isLoading = true, error = null) }
            try {
                val list = repository.getAllSurahs()
                _listState.update { it.copy(surahs = list, filtered = list, isLoading = false) }
            } catch (e: Exception) {
                _listState.update { it.copy(isLoading = false, error = "تعذّر تحميل القرآن الكريم") }
            }
        }
    }

    fun search(q: String) {
        val all = _listState.value.surahs
        val normalizedQuery = q.normalizeArabicSearch()
        _listState.update { it.copy(
            query = q,
            filtered = if (normalizedQuery.isBlank()) all else all.filter { s ->
                s.name.normalizeArabicSearch().contains(normalizedQuery) ||
                    s.englishName.normalizeArabicSearch().contains(normalizedQuery) ||
                    s.englishNameTranslation.normalizeArabicSearch().contains(normalizedQuery)
            }
        )}
    }

    // ── Reading ──────────────────────────────────────────────────────────

    private val _readingState = MutableStateFlow(QuranReadingState())
    val readingState: StateFlow<QuranReadingState> = _readingState.asStateFlow()
    val quranFontSizeSp: StateFlow<Int> = settingsRepository.settings
        .map { it.quranFontSizeSp }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 22)

    fun loadSurah(id: Int) {
        viewModelScope.launch {
            _readingState.update { it.copy(isLoading = true, error = null) }
            try {
                val surah   = repository.getSurahArabic(id)
                val english = repository.getSurahEnglish(id)
                val engMap  = english.associate { it.numberInSurah to it.text }
                _readingState.update { it.copy(surah = surah, englishAyahs = engMap, isLoading = false) }
                loadReciters(id)
            } catch (e: Exception) {
                _readingState.update { it.copy(isLoading = false, error = "تعذّر تحميل السورة") }
            }
        }
    }

    fun loadReciters(surahId: Int) {
        viewModelScope.launch {
            _readingState.update { it.copy(isRecitersLoading = true) }
            try {
                val reciters = repository.getAudioEditions()
                val defaultReciterId = settingsRepository.settings.firstOrNull()?.defaultReciterId
                val selected = _readingState.value.selectedReciter
                    ?: reciters.firstOrNull { it.identifier == defaultReciterId }
                    ?: reciters.firstOrNull()
                _readingState.update { it.copy(reciters = reciters, selectedReciter = selected, isRecitersLoading = false) }
                selected?.let { loadAudioAyahs(surahId, it.identifier) }
            } catch (e: Exception) {
                _readingState.update { it.copy(isRecitersLoading = false) }
            }
        }
    }

    fun selectReciter(surahId: Int, reciter: QuranEdition) {
        _readingState.update { it.copy(selectedReciter = reciter, audioAyahs = emptyMap()) }
        loadAudioAyahs(surahId, reciter.identifier)
    }

    private fun loadAudioAyahs(surahId: Int, edition: String) {
        viewModelScope.launch {
            try {
                val audio = repository.getSurahAudio(surahId, edition)
                val map = audio.ayahs.mapNotNull { ayah ->
                    ayah.audio?.let { ayah.numberInSurah to it }
                }.toMap()
                _readingState.update { it.copy(audioAyahs = map) }
            } catch (e: Exception) {
                _readingState.update { it.copy(audioAyahs = emptyMap()) }
            }
        }
    }

    fun clearReading() { _readingState.value = QuranReadingState() }
}
