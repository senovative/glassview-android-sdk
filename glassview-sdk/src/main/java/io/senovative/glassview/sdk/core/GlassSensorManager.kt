package io.senovative.glassview.sdk.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Singleton that efficiently tracks device tilt via the `SensorManager` to drive
 * the tilt specular highlight effect. It only registers the listener when there are
 * active subscribers, preserving battery.
 */
object GlassSensorManager : SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var rotationVectorSensor: Sensor? = null

    private val _tiltFlow = MutableStateFlow(Pair(0f, 0f))
    
    /** Emits (Pitch, Roll) each bounded roughly between -1f and 1f. */
    val tiltFlow: StateFlow<Pair<Float, Float>> = _tiltFlow.asStateFlow()

    private var activeSubscribers = 0
    private var lastUpdateMs = 0L

    /** Current pitch (-1f to 1f) for non-reactive/View-based sampling. */
    var currentPitch: Float = 0f
        private set

    /** Current roll (-1f to 1f) for non-reactive/View-based sampling. */
    var currentRoll: Float = 0f
        private set

    @Synchronized
    fun register(context: Context) {
        if (activeSubscribers == 0) {
            startListening(context)
        }
        activeSubscribers++
    }

    @Synchronized
    fun unregister() {
        activeSubscribers--
        if (activeSubscribers <= 0) {
            activeSubscribers = 0
            stopListening()
        }
    }

    private val viewListeners = mutableSetOf<() -> Unit>()

    @Synchronized
    fun addViewListener(context: Context, listener: () -> Unit) {
        viewListeners.add(listener)
        register(context)
    }

    @Synchronized
    fun removeViewListener(listener: () -> Unit) {
        if (viewListeners.remove(listener)) {
            unregister()
        }
    }

    private fun startListening(context: Context) {
        if (sensorManager == null) {
            sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        }
        sensorManager?.let { sm ->
            rotationVectorSensor = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
                ?: sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            rotationVectorSensor?.let { sensor ->
                sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    private fun stopListening() {
        sensorManager?.unregisterListener(this)
        _tiltFlow.value = Pair(0f, 0f)
        currentPitch = 0f
        currentRoll = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val now = System.currentTimeMillis()
        if (now - lastUpdateMs < 16) return // Cap at ~60fps

        var pitch = 0f
        var roll = 0f

        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            pitch = (y / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
            roll = (-x / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
        } else {
            val rotationMatrix = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            val orientation = FloatArray(3)
            SensorManager.getOrientation(rotationMatrix, orientation)
            // orientation[1] is pitch, orientation[2] is roll
            // Map roughly to -1f to 1f. Typical viewing angle variation is within +/- 45 degrees (~0.78 rad)
            pitch = (orientation[1] / 0.78f).coerceIn(-1f, 1f)
            roll = (orientation[2] / 0.78f).coerceIn(-1f, 1f)
        }

        // Update if change is significant enough to avoid micro-jitter
        if (abs(currentPitch - pitch) > 0.02f || abs(currentRoll - roll) > 0.02f) {
            currentPitch = pitch
            currentRoll = roll
            _tiltFlow.value = Pair(pitch, roll)
            lastUpdateMs = now
            viewListeners.forEach { it.invoke() }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
