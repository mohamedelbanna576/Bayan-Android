package com.bayan.app.ui.screens.radio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bayan.app.data.model.RadioStation
import com.bayan.app.data.repository.RadioRepository
import com.bayan.app.service.RadioService
import com.bayan.app.util.normalizeArabicSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RadioUiState(
    val stations: List<RadioStation> = emptyList(),
    val filtered: List<RadioStation> = emptyList(),
    val query: String = "",
    val currentStation: RadioStation? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val isListLoading: Boolean = true,
    val error: String? = null,
    val endedCount: Int = 0,
)

@HiltViewModel
class RadioViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: RadioRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RadioUiState())
    val state: StateFlow<RadioUiState> = _state.asStateFlow()

    private var radioService: RadioService? = null
    private var bound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            radioService = (binder as RadioService.RadioBinder).service
            radioService?.state?.let { svcState ->
                viewModelScope.launch {
                    svcState.collect { s ->
                        _state.update { it.copy(currentStation = s.station, isPlaying = s.isPlaying, isLoading = s.isLoading, endedCount = s.endedCount) }
                    }
                }
            }
            bound = true
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            radioService = null
            bound = false
        }
    }

    init {
        val intent = Intent(context, RadioService::class.java)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        loadRadios()
    }

    fun loadRadios() {
        if (_state.value.stations.isNotEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isListLoading = true, error = null) }
            try {
                val stations = repository.getRadios()
                _state.update { it.copy(stations = stations, filtered = filterStations(stations, it.query), isListLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isListLoading = false, error = "تعذّر تحميل الإذاعات") }
            }
        }
    }

    fun search(q: String) {
        _state.update { it.copy(query = q, filtered = filterStations(it.stations, q)) }
    }

    fun play(station: RadioStation) {
        _state.update { it.copy(isLoading = true) }
        radioService?.play(station) ?: run {
            val intent = Intent(context, RadioService::class.java).apply {
                action = RadioService.ACTION_PLAY
                putExtra(RadioService.EXTRA_URL, station.url)
                putExtra(RadioService.EXTRA_NAME, station.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun pause()  { radioService?.pause() }
    fun resume() { radioService?.resume() }
    fun stop()   { radioService?.stop();  _state.update { it.copy(currentStation = null, isPlaying = false) } }

    override fun onCleared() {
        if (bound) context.unbindService(connection)
    }
}

private fun filterStations(stations: List<RadioStation>, query: String): List<RadioStation> {
    if (query.isBlank()) return stations
    val q = query.normalizeArabicSearch()
    return stations.filter { it.name.normalizeArabicSearch().contains(q) }
}
