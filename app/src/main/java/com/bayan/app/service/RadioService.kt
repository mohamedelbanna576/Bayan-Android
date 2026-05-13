package com.bayan.app.service

import android.app.*
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.bayan.app.BayanApplication
import com.bayan.app.MainActivity
import com.bayan.app.R
import com.bayan.app.data.model.RadioStation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RadioServiceState(
    val station: RadioStation? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val endedCount: Int = 0,
)

class RadioService : Service() {

    private lateinit var player: ExoPlayer
    private val binder = RadioBinder()
    private var playlistStations: List<RadioStation> = emptyList()

    private val _state = MutableStateFlow(RadioServiceState())
    val state = _state.asStateFlow()

    inner class RadioBinder : Binder() {
        val service: RadioService get() = this@RadioService
    }

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying, isLoading = false) }
                updateNotification()
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_BUFFERING) _state.update { it.copy(isLoading = true) }
                if (state == Player.STATE_ENDED) _state.update { it.copy(isPlaying = false, isLoading = false, endedCount = it.endedCount + 1) }
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val index = player.currentMediaItemIndex
                val station = playlistStations.getOrNull(index)
                _state.update { it.copy(station = station ?: it.station, isLoading = false) }
                updateNotification()
            }
        })
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val url  = intent.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
                val name = intent.getStringExtra(EXTRA_NAME) ?: ""
                val station = RadioStation(0, name, url)
                play(station)
            }
            ACTION_PAUSE  -> pause()
            ACTION_RESUME -> resume()
            ACTION_STOP   -> { stop(); stopSelf() }
        }
        return START_STICKY
    }

    fun play(station: RadioStation) {
        playlistStations = listOf(station)
        _state.update { it.copy(station = station, isLoading = true, isPlaying = false) }
        startForeground(NOTIFICATION_ID, buildNotification(station.name, true))
        player.setMediaItem(station.toMediaItem())
        player.prepare()
        player.play()
    }

    fun playPlaylist(stations: List<RadioStation>, startIndex: Int = 0) {
        if (stations.isEmpty()) return
        val currentStation = stations.getOrNull(startIndex) ?: stations.first()
        playlistStations = stations
        _state.update { it.copy(station = currentStation, isLoading = true, isPlaying = false) }
        startForeground(NOTIFICATION_ID, buildNotification(currentStation.name, true))
        player.setMediaItems(stations.map { it.toMediaItem() })
        player.seekTo(startIndex, 0)
        player.prepare()
        player.play()
    }

    fun seekTo(index: Int) {
        player.seekTo(index, 0)
    }

    fun pause() {
        player.pause()
        _state.update { it.copy(isPlaying = false) }
        updateNotification()
    }

    fun resume() {
        player.play()
        _state.update { it.copy(isPlaying = true) }
        updateNotification()
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        playlistStations = emptyList()
        _state.update { RadioServiceState() }
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun RadioStation.toMediaItem(): MediaItem {
        return MediaItem.Builder()
            .setUri(url)
            .setMediaId(id.toString())
            .setMediaMetadata(MediaMetadata.Builder().setTitle(name).build())
            .build()
    }

    private fun updateNotification() {
        val station = _state.value.station ?: return
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(station.name, _state.value.isPlaying))
    }

    private fun buildNotification(stationName: String, isPlaying: Boolean): Notification {
        val contentIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val pauseResumeIntent = PendingIntent.getService(
            this, 1,
            Intent(this, RadioService::class.java).apply { action = if (isPlaying) ACTION_PAUSE else ACTION_RESUME },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, RadioService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, BayanApplication.RADIO_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("بيان - الإذاعة")
            .setContentText(stationName)
            .setContentIntent(contentIntent)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                pauseResumeIntent,
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", stopIntent)
            .setOngoing(isPlaying)
            .setSilent(true)
            .build()
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY   = "com.bayan.app.RADIO_PLAY"
        const val ACTION_PAUSE  = "com.bayan.app.RADIO_PAUSE"
        const val ACTION_RESUME = "com.bayan.app.RADIO_RESUME"
        const val ACTION_STOP   = "com.bayan.app.RADIO_STOP"
        const val EXTRA_URL     = "extra_url"
        const val EXTRA_NAME    = "extra_name"
        const val NOTIFICATION_ID = 1001
    }
}
