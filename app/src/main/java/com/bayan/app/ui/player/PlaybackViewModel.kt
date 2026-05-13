package com.bayan.app.ui.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bayan.app.data.model.RadioStation
import com.bayan.app.service.RadioService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * App-wide playback state holder. Binds to [RadioService] once and exposes the
 * current playing track (radio station or Quran ayah) so a persistent mini
 * player can be rendered from the root [com.bayan.app.ui.navigation.BayanNavHost]
 * regardless of the active screen.
 */
data class PlaybackUiState(
    val station: RadioStation? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
)

@HiltViewModel
class PlaybackViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var service: RadioService? = null
    private var bound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val svc = (binder as? RadioService.RadioBinder)?.service ?: return
            service = svc
            bound = true
            viewModelScope.launch {
                svc.state.collect { s ->
                    _state.update {
                        it.copy(station = s.station, isPlaying = s.isPlaying, isLoading = s.isLoading)
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            bound = false
        }
    }

    init {
        context.bindService(
            Intent(context, RadioService::class.java),
            connection,
            Context.BIND_AUTO_CREATE,
        )
    }

    fun pauseOrResume() {
        val svc = service ?: return
        if (_state.value.isPlaying) svc.pause() else svc.resume()
    }

    fun stop() {
        service?.stop()
        _state.update { PlaybackUiState() }
    }

    override fun onCleared() {
        if (bound) runCatching { context.unbindService(connection) }
        super.onCleared()
    }
}
