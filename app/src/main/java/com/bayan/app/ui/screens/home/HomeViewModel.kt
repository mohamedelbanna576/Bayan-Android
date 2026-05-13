package com.bayan.app.ui.screens.home

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bayan.app.data.model.PrayerEntry
import com.bayan.app.data.repository.PrayerRepository
import com.bayan.app.data.repository.SettingsRepository
import com.bayan.app.notifications.PrayerNotificationScheduler
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

data class HomeUiState(
    val prayers: List<PrayerEntry> = emptyList(),
    val cityName: String = "جاري تحديد الموقع",
    val isLoading: Boolean = true,
    val error: String? = null,
    val sunrise: String = "",
    val imsak: String = "",
    val hijriDate: String = "",
    val gregorianDate: String = "",
    val nextPrayerCountdown: String = "",
    val prayedCount: Int = 0,
)

val VERSES_OF_DAY = listOf(
    Triple("أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", "Verily, in the remembrance of Allah do hearts find rest.", "الرعد ١٣:٢٨"),
    Triple("إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Indeed, with hardship will be ease.", "الشرح ٩٤:٦"),
    Triple("وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا", "And whoever fears Allah — He will make for him a way out.", "الطلاق ٦٥:٢"),
    Triple("فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "For indeed, with hardship will be ease.", "الشرح ٩٤:٥"),
    Triple("وَعَسَىٰ أَن تَكْرَهُوا شَيْئًا وَهُوَ خَيْرٌ لَّكُمْ", "But perhaps you hate a thing and it is good for you.", "البقرة ٢:٢١٦"),
    Triple("وَبَشِّرِ الصَّابِرِينَ", "And give good tidings to the patient.", "البقرة ٢:١٥٥"),
    Triple("إِنَّ اللَّهَ مَعَ الصَّابِرِينَ", "Indeed, Allah is with the patient.", "البقرة ٢:١٥٣"),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val prayerRepository: PrayerRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationScheduler: PrayerNotificationScheduler,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        startCountdownTimer()
    }

    fun showLocationPermissionRequired() {
        _uiState.update {
            if (it.prayers.isEmpty()) {
                it.copy(
                    isLoading = false,
                    cityName = "إذن الموقع مطلوب",
                    error = "امنح إذن الموقع لعرض مواقيت الصلاة"
                )
            } else {
                it
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun loadPrayers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val location = getLocation()
                if (location == null) {
                    _uiState.update { it.copy(isLoading = false, cityName = "لم يتم تحديد الموقع", error = "تعذّر تحديد موقعك") }
                    return@launch
                }
                val lat = location.latitude
                val lng = location.longitude
                val cityName = resolveCityName(lat, lng)
                val settings = settingsRepository.settings.firstOrNull()
                val method = settings?.calculationMethod ?: 5
                val result = prayerRepository.getPrayerTimes(lat, lng, method)
                _uiState.update {
                    it.copy(
                        prayers = result.prayers,
                        cityName = cityName,
                        sunrise = result.sunrise,
                        imsak = result.imsak,
                        hijriDate = result.hijriDate,
                        gregorianDate = result.gregorianDate,
                        isLoading = false,
                    )
                }
                updateCountdown()

                // Cache raw 24h times (rawTime field) for the alarm scheduler
                val rawTimesMap = result.prayers.associate { it.key to it.rawTime }
                settingsRepository.savePrayerTimes(rawTimesMap)
                settingsRepository.savePrayerLocation(lat, lng)

                // Reschedule alarms if prayer notifications are enabled
                if (settings?.prayerNotifications == true) {
                    notificationScheduler.schedulePrayers(rawTimesMap, settings.notificationOffsetMinutes)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = "تعذّر جلب مواقيت الصلاة") }
            }
        }
    }

    private fun startCountdownTimer() {
        viewModelScope.launch {
            while (true) {
                delay(30_000)
                updateCountdown()
            }
        }
    }

    private fun updateCountdown() {
        val prayers = _uiState.value.prayers
        if (prayers.isEmpty()) return
        val next = prayers.firstOrNull { it.isNext } ?: return
        val now = Calendar.getInstance()
        val curMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val parts = next.rawTime.split(":")
        val targetMin = (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 +
                (parts.getOrNull(1)?.toIntOrNull() ?: 0)
        val diff = if (targetMin <= curMin && next.key == "Fajr") {
            targetMin + 24 * 60 - curMin
        } else {
            targetMin - curMin
        }
        val countdown = if (diff > 0) {
            val h = diff / 60
            val m = diff % 60
            if (h > 0) "بعد ${h} س ${m} د" else "بعد ${m} د"
        } else ""

        val prayedCount = prayers.count { p ->
            val pp = p.rawTime.split(":")
            val mins = (pp.getOrNull(0)?.toIntOrNull() ?: 0) * 60 +
                    (pp.getOrNull(1)?.toIntOrNull() ?: 0)
            curMin >= mins
        }

        _uiState.update { it.copy(nextPrayerCountdown = countdown, prayedCount = prayedCount) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLocation(): Location? = try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).await()
            ?: client.lastLocation.await()
    } catch (e: Exception) { null }

    private suspend fun resolveCityName(lat: Double, lng: Double): String {
        return withContext(Dispatchers.IO) {
            try {
                val address = Geocoder(context, Locale("ar", "EG")).firstAddressFromLocation(lat, lng)
                address?.locality
                    ?: address?.subAdminArea
                    ?: address?.adminArea
                    ?: "موقعك الحالي"
            } catch (e: Exception) {
                "موقعك الحالي"
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun Geocoder.firstAddressFromLocation(lat: Double, lng: Double): Address? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCoroutine { continuation ->
                getFromLocation(lat, lng, 1) { addresses ->
                    continuation.resume(addresses.firstOrNull())
                }
            }
        } else {
            getFromLocation(lat, lng, 1)?.firstOrNull()
        }
    }
}
