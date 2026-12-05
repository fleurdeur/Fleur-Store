package com.fleur.store.ui.theme

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

data class Tilt(val x: Float, val y: Float)

@Composable
fun rememberTilt(enabled: Boolean): Tilt {
    if (!enabled) return Tilt(0f, 0f)
    val context = LocalContext.current
    var tilt by remember { mutableStateOf(Tilt(0f, 0f)) }
    DisposableEffect(Unit) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val values = event?.values ?: return
                tilt = Tilt(
                    x = (values[1] / 9.81f).coerceIn(-1f, 1f),
                    y = (values[0] / 9.81f).coerceIn(-1f, 1f),
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensor?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { manager?.unregisterListener(listener) }
    }
    return tilt
}