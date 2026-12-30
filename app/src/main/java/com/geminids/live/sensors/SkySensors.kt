package com.geminids.live.sensors

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.geminids.live.astronomy.SkyMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class OrientationState(
    val azimuthDeg: Double = 78.0,
    val altitudeDeg: Double = 46.0,
    val needsCalibration: Boolean = false,
    val hasLiveSensor: Boolean = false
)

data class LocationState(
    val lat: Double = SkyMath.DEFAULT_LAT,
    val lon: Double = SkyMath.DEFAULT_LON,
    val isLiveGps: Boolean = false,
    val label: String = "19.0303°N, 72.8881°E"
)

class SkySensors(private val context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _orientation = MutableStateFlow(OrientationState())
    val orientation: StateFlow<OrientationState> = _orientation.asStateFlow()

    private val _location = MutableStateFlow(LocationState())
    val location: StateFlow<LocationState> = _location.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false
    private var useRotationVector = false
    private var smoothedAz = 78.0
    private var smoothedAlt = 46.0
    private var calibrationLow = false
    private var listeningGps = false

    private val locationListener = LocationListener { loc ->
        updateLocation(loc)
    }

    private fun updateLocation(loc: Location) {
        val latDir = if (loc.latitude >= 0) "N" else "S"
        val lonDir = if (loc.longitude >= 0) "E" else "W"
        val lbl = String.format(
            "%.4f°%s, %.4f°%s",
            abs(loc.latitude), latDir,
            abs(loc.longitude), lonDir
        )
        _location.value = LocationState(
            lat = loc.latitude,
            lon = loc.longitude,
            isLiveGps = true,
            label = lbl
        )
    }

    fun startOrientation() {
        val rotVec = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotVec != null) {
            useRotationVector = true
            sensorManager.registerListener(this, rotVec, SensorManager.SENSOR_DELAY_GAME)
        } else {
            useRotationVector = false
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
            sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    fun stopOrientation() {
        sensorManager.unregisterListener(this)
    }

    @SuppressLint("MissingPermission")
    fun startGpsIfPermitted() {
        if (listeningGps) return
        try {
            val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val netEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            val last = when {
                gpsEnabled -> locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                netEnabled -> locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                else -> null
            }
            if (last != null) updateLocation(last)

            if (gpsEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    5000L,
                    5f,
                    locationListener
                )
                listeningGps = true
            } else if (netEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    10000L,
                    15f,
                    locationListener
                )
                listeningGps = true
            }
        } catch (_: SecurityException) {
            // Permission not granted; keep pinned Mumbai coordinates
        } catch (_: Exception) {
            // Graceful fallback
        }
    }

    fun stopGps() {
        if (!listeningGps) return
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
        listeningGps = false
    }

    fun resetToPinnedCoordinates() {
        stopGps()
        _location.value = LocationState(
            lat = SkyMath.DEFAULT_LAT,
            lon = SkyMath.DEFAULT_LON,
            isLiveGps = false,
            label = "19.0303°N, 72.8881°E"
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        var updated = false
        if (useRotationVector && event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            updated = true
        } else if (!useRotationVector) {
            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                System.arraycopy(event.values, 0, accelValues, 0, 3)
                hasAccel = true
            } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                System.arraycopy(event.values, 0, magValues, 0, 3)
                hasMag = true
            }
            if (hasAccel && hasMag) {
                updated = SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)
            }
        }

        if (updated) {
            // Remap so back of phone points into the sky dome
            SensorManager.remapCoordinateSystem(
                rotationMatrix,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Z,
                remappedMatrix
            )
            SensorManager.getOrientation(remappedMatrix, orientationAngles)
            val rawAz = SkyMath.normalize360(Math.toDegrees(orientationAngles[0].toDouble()))
            val rawAlt = (-Math.toDegrees(orientationAngles[1].toDouble())).coerceIn(-90.0, 90.0)

            val alpha = 0.14
            val azDelta = SkyMath.shortestAngleDiff(rawAz, smoothedAz)
            smoothedAz = SkyMath.normalize360(smoothedAz + alpha * azDelta)
            smoothedAlt = (smoothedAlt + alpha * (rawAlt - smoothedAlt)).coerceIn(-90.0, 90.0)

            _orientation.value = OrientationState(
                azimuthDeg = smoothedAz,
                altitudeDeg = smoothedAlt,
                needsCalibration = calibrationLow,
                hasLiveSensor = true
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            calibrationLow = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
        }
    }

    fun triggerLockHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(28, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createOneShot(28, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
    }
}
