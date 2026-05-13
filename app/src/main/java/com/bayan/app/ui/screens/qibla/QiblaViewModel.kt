package com.bayan.app.ui.screens.qibla

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import kotlin.math.*

// Kaaba coordinates
private const val MECCA_LAT = 21.4225
private const val MECCA_LNG = 39.8262

data class QiblaUiState(
    val qiblaBearing: Float = 0f,          // degrees from North to Qibla (absolute)
    val deviceAzimuth: Float = 0f,          // device heading in degrees (0 = North)
    val needleAngle: Float = 0f,            // qiblaBearing - deviceAzimuth (relative to screen)
    val distanceKm: Int = 0,
    val hasLocation: Boolean = false,
    val hasSensor: Boolean = false,
    val isLoadingLocation: Boolean = true,
    val locationError: String? = null,
)

@HiltViewModel
class QiblaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel(), SensorEventListener {

    private val _uiState = MutableStateFlow(QiblaUiState())
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometerReading = FloatArray(3)
    private val magnetometerReading  = FloatArray(3)
    private val rotationMatrix       = FloatArray(9)
    private val orientationAngles    = FloatArray(3)

    init {
        registerSensors()
        loadLocation()
    }

    private fun registerSensors() {
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val hasSensors = accel != null && magnet != null
        _uiState.update { it.copy(hasSensor = hasSensors) }
        if (hasSensors) {
            sensorManager.registerListener(this, accel,  SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(this, magnet, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER  -> System.arraycopy(event.values, 0, accelerometerReading, 0, 3)
            Sensor.TYPE_MAGNETIC_FIELD -> System.arraycopy(event.values, 0, magnetometerReading, 0, 3)
            else -> return
        }
        if (SensorManager.getRotationMatrix(rotationMatrix, null, accelerometerReading, magnetometerReading)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val azimuthRad = orientationAngles[0]
            val azimuthDeg = Math.toDegrees(azimuthRad.toDouble()).toFloat().let { deg ->
                (deg + 360f) % 360f
            }
            _uiState.update { state ->
                val needle = (state.qiblaBearing - azimuthDeg + 360f) % 360f
                state.copy(deviceAzimuth = azimuthDeg, needleAngle = needle)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    @SuppressLint("MissingPermission")
    private fun loadLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLocation = true, locationError = null) }
            try {
                val loc: Location? = LocationServices
                    .getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                    .await()
                if (loc != null) {
                    val bearing  = calculateQiblaBearing(loc.latitude, loc.longitude)
                    val distance = haversineKm(loc.latitude, loc.longitude, MECCA_LAT, MECCA_LNG)
                    _uiState.update { state ->
                        val needle = (bearing - state.deviceAzimuth + 360f) % 360f
                        state.copy(
                            qiblaBearing      = bearing,
                            needleAngle       = needle,
                            distanceKm        = distance,
                            hasLocation       = true,
                            isLoadingLocation = false,
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoadingLocation = false, locationError = "تعذّر تحديد موقعك") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoadingLocation = false, locationError = "تعذّر تحديد موقعك") }
            }
        }
    }

    fun retry() = loadLocation()

    private fun calculateQiblaBearing(userLat: Double, userLng: Double): Float {
        val lat1 = Math.toRadians(userLat)
        val lat2 = Math.toRadians(MECCA_LAT)
        val dLng = Math.toRadians(MECCA_LNG - userLng)
        val x = cos(lat2) * sin(dLng)
        val y = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val bearing = Math.toDegrees(atan2(x, y)).toFloat()
        return (bearing + 360f) % 360f
    }

    private fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return (r * 2 * atan2(sqrt(a), sqrt(1 - a))).toInt()
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.unregisterListener(this)
    }
}
