package app.wmap.ui.kit.glass

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlin.math.abs

private const val REST_ANGLE = 55f
private const val TILT_RANGE = 70f

/** Smaller turns are invisible, and each one redraws all glass on the screen. */
private const val STEP = 4f
private const val SMOOTHING = 0.15f

/** Direction of the light on the rims of glass, in degrees. */
val LocalGlassLight = staticCompositionLocalOf<FloatState> { mutableFloatStateOf(REST_ANGLE) }

/** Light that moves along the rims when the phone is tilted sideways. */
@Composable
fun rememberTiltLight(): FloatState {
    val context = LocalContext.current
    val angle = remember { mutableFloatStateOf(REST_ANGLE) }
    LifecycleStartEffect(context) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val listener = object : SensorEventListener {
            private var smooth = REST_ANGLE

            override fun onSensorChanged(event: SensorEvent) {
                val tilt = (event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                smooth += (REST_ANGLE + TILT_RANGE * tilt - smooth) * SMOOTHING
                if (abs(smooth - angle.floatValue) >= STEP) angle.floatValue = smooth
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY)?.let {
            sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onStopOrDispose { sensors?.unregisterListener(listener) }
    }
    return angle
}
