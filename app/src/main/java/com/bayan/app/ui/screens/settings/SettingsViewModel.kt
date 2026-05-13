package com.bayan.app.ui.screens.settings

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bayan.app.data.db.BayanDatabase
import com.bayan.app.data.model.QuranEdition
import com.bayan.app.data.repository.PrayerRepository
import com.bayan.app.data.repository.QuranRepository
import com.bayan.app.data.repository.AppSettings
import com.bayan.app.data.repository.SettingsRepository
import com.bayan.app.notifications.PrayerNotificationScheduler
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: SettingsRepository,
    private val quranRepository: QuranRepository,
    private val prayerRepository: PrayerRepository,
    private val scheduler: PrayerNotificationScheduler,
    private val db: BayanDatabase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val settings = repo.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )
    private val _reciters = MutableStateFlow<List<QuranEdition>>(emptyList())
    val reciters = _reciters.asStateFlow()
    private val _recitersLoading = MutableStateFlow(false)
    val recitersLoading = _recitersLoading.asStateFlow()

    val canScheduleExactAlarms: Boolean get() = scheduler.canScheduleExactAlarms

    fun setPrayerNotifications(enabled: Boolean) = viewModelScope.launch {
        repo.setPrayerNotifications(enabled)
        if (enabled) {
            val current = repo.settings.firstOrNull() ?: return@launch
            val times   = repo.getSavedPrayerTimes()
            if (times.isNotEmpty()) scheduler.schedulePrayers(times, current.notificationOffsetMinutes)
        } else {
            scheduler.cancelAll()
        }
    }

    fun setNotificationOffset(v: Int) = viewModelScope.launch {
        repo.setNotificationOffset(v)
        val current = repo.settings.firstOrNull() ?: return@launch
        if (current.prayerNotifications) {
            val times = repo.getSavedPrayerTimes()
            if (times.isNotEmpty()) scheduler.schedulePrayers(times, v)
        }
    }

    fun setCalculationMethod(v: Int) = viewModelScope.launch {
        repo.setCalculationMethod(v)
        reloadPrayerTimesWithMethod(v)
    }

    @SuppressLint("MissingPermission")
    private suspend fun reloadPrayerTimesWithMethod(method: Int) {
        try {
            val loc: Location? = LocationServices
                .getFusedLocationProviderClient(context)
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                .await()
            if (loc == null) return
            val result = prayerRepository.getPrayerTimes(loc.latitude, loc.longitude, method)
            val rawTimesMap = result.prayers.associate { it.key to it.rawTime }
            repo.savePrayerTimes(rawTimesMap)
            val settings = repo.settings.firstOrNull()
            if (settings?.prayerNotifications == true) {
                scheduler.schedulePrayers(rawTimesMap, settings.notificationOffsetMinutes)
            }
        } catch (_: Exception) { }
    }
    fun setDefaultReciter(v: String)  = viewModelScope.launch { repo.setDefaultReciter(v) }
    fun setQuranFontSize(v: Int)      = viewModelScope.launch { repo.setQuranFontSize(v) }
    fun setDarkMode(v: Int)           = viewModelScope.launch { repo.setDarkMode(v) }

    fun loadReciters() {
        if (_reciters.value.isNotEmpty() || _recitersLoading.value) return
        viewModelScope.launch {
            _recitersLoading.value = true
            try {
                _reciters.value = quranRepository.getAudioEditions()
            } catch (_: Exception) {
                _reciters.value = emptyList()
            } finally {
                _recitersLoading.value = false
            }
        }
    }

    fun clearCache() = viewModelScope.launch {
        db.quranDao().deleteAllAyahs()
        db.quranDao().deleteAllSurahs()
    }
}
