package com.bayan.app.ui.screens.tafsir

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bayan.app.data.model.QuranEdition
import com.bayan.app.data.model.SurahDetail
import com.bayan.app.data.model.SurahInfo
import com.bayan.app.data.repository.QuranRepository
import com.bayan.app.util.normalizeArabicSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TafsirListState(
    val surahs: List<SurahInfo> = emptyList(),
    val filtered: List<SurahInfo> = emptyList(),
    val editions: List<QuranEdition> = emptyList(),
    val selectedEdition: QuranEdition? = null,
    val query: String = "",
    val isLoading: Boolean = true,
    val isEditionsLoading: Boolean = true,
    val error: String? = null,
)

data class TafsirReadingState(
    val surah: SurahDetail? = null,
    val tafsirMap: Map<Int, String> = emptyMap(),
    val editionName: String = "",
    val isLoading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class TafsirViewModel @Inject constructor(
    private val repository: QuranRepository,
) : ViewModel() {

    private val _listState = MutableStateFlow(TafsirListState())
    val listState: StateFlow<TafsirListState> = _listState.asStateFlow()

    fun loadSurahs() {
        if (_listState.value.surahs.isNotEmpty()) return
        viewModelScope.launch {
            _listState.update { it.copy(isLoading = true) }
            try {
                val list = repository.getAllSurahs()
                _listState.update { it.copy(surahs = list, filtered = list, isLoading = false) }
                loadTafsirEditions()
            } catch (e: Exception) {
                _listState.update { it.copy(isLoading = false, error = "تعذّر التحميل") }
            }
        }
    }

    fun loadTafsirEditions() {
        viewModelScope.launch {
            _listState.update { it.copy(isEditionsLoading = true) }
            try {
                val editions = repository.getTafsirEditions()
                _listState.update { it.copy(editions = editions, selectedEdition = it.selectedEdition ?: editions.firstOrNull(), isEditionsLoading = false) }
            } catch (e: Exception) {
                _listState.update { it.copy(isEditionsLoading = false) }
            }
        }
    }

    fun selectEdition(edition: QuranEdition) {
        _listState.update { it.copy(selectedEdition = edition) }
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

    private val _readingState = MutableStateFlow(TafsirReadingState())
    val readingState: StateFlow<TafsirReadingState> = _readingState.asStateFlow()

    fun loadTafsir(id: Int, edition: String) {
        viewModelScope.launch {
            _readingState.update { it.copy(isLoading = true) }
            try {
                val surah  = repository.getSurahArabic(id)
                val tafsir = repository.getSurahTafsir(id, edition)
                val map    = tafsir.associate { it.numberInSurah to it.text }
                // Prefer the already-loaded editions list; fall back to fetching if empty.
                val editions = _listState.value.editions.ifEmpty {
                    try { repository.getTafsirEditions() } catch (_: Exception) { emptyList() }
                }
                val displayName = editions.firstOrNull { it.identifier == edition }?.name ?: edition
                _readingState.update { it.copy(surah = surah, tafsirMap = map, editionName = displayName, isLoading = false) }
            } catch (e: Exception) {
                _readingState.update { it.copy(isLoading = false, error = "تعذّر التحميل") }
            }
        }
    }

    fun clearReading() { _readingState.value = TafsirReadingState() }
}
