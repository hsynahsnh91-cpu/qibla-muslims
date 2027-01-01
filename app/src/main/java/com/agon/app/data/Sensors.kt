package com.agon.app.data

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** [heading] is relative to true north. */
data class CompassReading(val heading: Float, val tilted: Boolean, val lowAccuracy: Boolean, val interference: Boolean)

fun hasCompass(context: Context): Boolean {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val magnetic = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
    return magnetic && (sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null || sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null)
}

fun compassFlow(context: Context, latitude: Double, longitude: Double): Flow<CompassReading> = callbackFlow {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val display = (context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager).getDisplay(Display.DEFAULT_DISPLAY)
    val declination = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 600f, System.currentTimeMillis()).declination
    val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val listener = object : SensorEventListener {
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var haveGravity = false
        var haveMagnet = false
        var lowAccuracy = false
        var interference = false
        var sx = 0.0
        var sy = 0.0
        var first = true

        override fun onSensorChanged(event: SensorEvent) {
            val r = FloatArray(9)
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> SensorManager.getRotationMatrixFromVector(r, event.values.copyOf(minOf(4, event.values.size)))
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    low(event.values, geomagnetic, !haveMagnet)
                    haveMagnet = true
                    val m = sqrt(event.values.sumOf { (it * it).toDouble() })
                    interference = m < 22 || m > 70
                    return
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    low(event.values, gravity, !haveGravity)
                    haveGravity = true
                    if (!haveMagnet || !SensorManager.getRotationMatrix(r, null, gravity, geomagnetic)) return
                }
                else -> return
            }
            val out = FloatArray(9)
            val (x, y) = when (display?.rotation) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(r, x, y, out)
            val o = FloatArray(3)
            SensorManager.getOrientation(out, o)
            val azimuth = o[0].toDouble()
            val k = if (first) 1.0 else 0.15
            first = false
            sx += k * (cos(azimuth) - sx)
            sy += k * (sin(azimuth) - sy)
            val heading = ((Math.toDegrees(atan2(sy, sx)) + declination + 360) % 360).toFloat()
            val tilted = abs(Math.toDegrees(o[1].toDouble())) > 35 || abs(Math.toDegrees(o[2].toDouble())) > 35
            trySend(CompassReading(heading, tilted, lowAccuracy, interference))
        }

        private fun low(src: FloatArray, dst: FloatArray, init: Boolean) {
            for (i in 0..2) dst[i] = if (init) src[i] else dst[i] + 0.12f * (src[i] - dst[i])
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) lowAccuracy = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
        }
    }

    val rate = SensorManager.SENSOR_DELAY_GAME
    magnet?.let { sm.registerListener(listener, it, rate) }
    if (rotationSensor != null) sm.registerListener(listener, rotationSensor, rate)
    else accel?.let { sm.registerListener(listener, it, rate) }
    awaitClose { sm.unregisterListener(listener) }
}
