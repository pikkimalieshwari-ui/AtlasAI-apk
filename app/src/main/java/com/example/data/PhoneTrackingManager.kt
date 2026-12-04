package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Looper
import com.example.model.PhoneTrackingState
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

class PhoneTrackingManager(context: Context) {

    private val locationProvider = LocationServices.getFusedLocationProviderClient(context)
    private val sensorService = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val orientationSensor: Sensor? = sensorService.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val _state = MutableStateFlow(PhoneTrackingState())
    val trackingState: StateFlow<PhoneTrackingState> = _state.asStateFlow()

    private val rotMatrix = FloatArray(9)
    private val orientRad = FloatArray(3)
    private var activeCallback: LocationCallback? = null

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val values = event?.values ?: return
            if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(rotMatrix, values)
                SensorManager.getOrientation(rotMatrix, orientRad)
                val deg = Math.toDegrees(orientRad[0].toDouble()).toFloat()
                val normalized = ((deg % 360f) + 360f) % 360f
                _state.update { it.copy(phoneHeadingDeg = normalized) }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun updatePermission(granted: Boolean) {
        _state.update { current ->
            val msg = when {
                !granted -> "Grant location permission for Follow My Phone tracking"
                current.isTracking -> current.statusMessage
                else -> "Phone GPS & compass ready"
            }
            current.copy(hasLocationPermission = granted, statusMessage = msg)
        }
    }

    @SuppressLint("MissingPermission")
    fun startTracking() {
        val snapshot = _state.value
        if (!snapshot.hasLocationPermission) {
            _state.update {
                it.copy(isTracking = false, statusMessage = "Location permission required")
            }
            return
        }
        if (snapshot.isTracking) return

        orientationSensor?.let { sensor ->
            sensorService.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_UI)
        }

        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
            .setMinUpdateIntervalMillis(500L)
            .build()

        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let(::handleLocationFix)
            }
        }
        activeCallback = cb
        locationProvider.requestLocationUpdates(req, cb, Looper.getMainLooper())
        locationProvider.lastLocation.addOnSuccessListener { cached ->
            if (cached != null) handleLocationFix(cached)
        }

        _state.update { it.copy(isTracking = true, statusMessage = "Acquiring GPS & compass fix…") }
    }

    fun stopTracking() {
        activeCallback?.let { locationProvider.removeLocationUpdates(it) }
        activeCallback = null
        sensorService.unregisterListener(sensorListener)
        _state.update { it.copy(isTracking = false, statusMessage = "Follow tracking stopped") }
    }

    fun resetAnchorToCurrent() {
        _state.update { current ->
            val lat = current.latitude
            val lon = current.longitude
            if (lat != null && lon != null) {
                current.copy(
                    anchorLatitude = lat,
                    anchorLongitude = lon,
                    distanceFromAnchorMeters = 0f,
                    bearingToPhoneDeg = 0f,
                    statusMessage = "Robot home anchor set to current location",
                )
            } else {
                current.copy(statusMessage = "Waiting for GPS fix before zeroing anchor")
            }
        }
    }

    fun markPacketSent(epochMs: Long) {
        _state.update { it.copy(lastPacketSentMs = epochMs) }
    }

    private fun handleLocationFix(loc: Location) {
        _state.update { prev ->
            val baseLat = prev.anchorLatitude ?: loc.latitude
            val baseLon = prev.anchorLongitude ?: loc.longitude
            val distAndBearing = FloatArray(2)
            Location.distanceBetween(baseLat, baseLon, loc.latitude, loc.longitude, distAndBearing)
            val normalizedBearing = ((distAndBearing[1] % 360f) + 360f) % 360f

            prev.copy(
                latitude = loc.latitude,
                longitude = loc.longitude,
                anchorLatitude = baseLat,
                anchorLongitude = baseLon,
                distanceFromAnchorMeters = distAndBearing[0],
                bearingToPhoneDeg = normalizedBearing,
                gpsAccuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null,
                speedMps = if (loc.hasSpeed()) loc.speed else null,
                statusMessage = "GPS ±${loc.accuracy.roundToInt()}m • Streaming vector to ATLAS",
            )
        }
    }
}
