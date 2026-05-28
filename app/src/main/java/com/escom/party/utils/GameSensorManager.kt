package com.escom.party.utils

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager as AndroidSensorManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/**
 * Gestor centralizado de sensores del dispositivo.
 * Maneja:
 * - Acelerómetro: detección de shake
 * - Sensor de luz: adaptación automática de brillo
 * - Giroscopio: (bonus) para inclinación
 */
class GameSensorManager(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? AndroidSensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    // Shake detection
    private val _isShaking = MutableStateFlow(false)
    val isShaking: StateFlow<Boolean> = _isShaking.asStateFlow()

    private val _shakeIntensity = MutableStateFlow(0f)
    val shakeIntensity: StateFlow<Float> = _shakeIntensity.asStateFlow()

    // Light sensor
    private val _lightLevel = MutableStateFlow(0f)
    val lightLevel: StateFlow<Float> = _lightLevel.asStateFlow()

    // Gyroscope rotation
    private val _gyroX = MutableStateFlow(0f)
    private val _gyroY = MutableStateFlow(0f)
    private val _gyroZ = MutableStateFlow(0f)
    val gyroX: StateFlow<Float> = _gyroX.asStateFlow()
    val gyroY: StateFlow<Float> = _gyroY.asStateFlow()
    val gyroZ: StateFlow<Float> = _gyroZ.asStateFlow()

    // Configuración
    private var shakeThreshold = 25f  // m/s²
    private var lightThreshold = 50f  // Lux (oscuro si < 50)

    // Control de habilitación
    private val _accelEnabled = MutableStateFlow(true)
    val accelEnabled: StateFlow<Boolean> = _accelEnabled.asStateFlow()

    private val _lightEnabled = MutableStateFlow(true)
    val lightEnabled: StateFlow<Boolean> = _lightEnabled.asStateFlow()

    private val _gyroEnabled = MutableStateFlow(true)
    val gyroEnabled: StateFlow<Boolean> = _gyroEnabled.asStateFlow()

    // Variables para cálculo de shake
    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var lastShakeTime = 0L
    private val shakeCooldown = 500L  // ms

    /**
     * Inicia la escucha de sensores seleccionados.
     * Llamar en onResume().
     */
    fun startListening() {
        if (_accelEnabled.value && accelerometer != null) {
            sensorManager?.registerListener(this, accelerometer, AndroidSensorManager.SENSOR_DELAY_NORMAL)
        }
        if (_lightEnabled.value && lightSensor != null) {
            sensorManager?.registerListener(this, lightSensor, AndroidSensorManager.SENSOR_DELAY_NORMAL)
        }
        if (_gyroEnabled.value && gyroscope != null) {
            sensorManager?.registerListener(this, gyroscope, AndroidSensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    /**
     * Detiene la escucha de sensores.
     * Llamar en onPause() para ahorrar batería.
     */
    fun stopListening() {
        sensorManager?.unregisterListener(this)
    }

    /**
     * Callback cuando hay un evento de sensor.
     */
    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> handleAccelerometerEvent(event)
            Sensor.TYPE_LIGHT -> handleLightEvent(event)
            Sensor.TYPE_GYROSCOPE -> handleGyroEvent(event)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        // No hacer nada
    }

    private fun handleAccelerometerEvent(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Calcular aceleración total (magnitud del vector)
        val acceleration = sqrt(x * x + y * y + z * z)

        // Detectar cambio rápido (shake)
        val lastAccel = sqrt(lastX * lastX + lastY * lastY + lastZ * lastZ)
        val delta = kotlin.math.abs(acceleration - lastAccel)

        _shakeIntensity.value = delta

        // Trigger shake event si el delta es suficientemente grande y pasó el cooldown
        val now = System.currentTimeMillis()
        if (delta > shakeThreshold && (now - lastShakeTime) > shakeCooldown) {
            _isShaking.value = true
            lastShakeTime = now

            // Reset shake flag después de un tiempo
            // En una app real, podrías hacer esto con un delay en una corrutina
        }

        lastX = x
        lastY = y
        lastZ = z
    }

    private fun handleLightEvent(event: SensorEvent) {
        val lux = event.values[0]
        _lightLevel.value = lux
    }

    private fun handleGyroEvent(event: SensorEvent) {
        _gyroX.value = event.values[0]
        _gyroY.value = event.values[1]
        _gyroZ.value = event.values[2]
    }

    /**
     * Determina si debería usarse modo oscuro según la luz ambiental.
     */
    fun shouldUseDarkMode(): Boolean = _lightLevel.value < lightThreshold

    /**
     * Configura el umbral de sensibilidad para shake.
     */
    fun setShakeThreshold(threshold: Float) {
        shakeThreshold = threshold
    }

    /**
     * Configura el umbral de luz para modo oscuro automático.
     */
    fun setLightThreshold(threshold: Float) {
        lightThreshold = threshold
    }

    /**
     * Habilita/deshabilita acelerómetro.
     */
    fun setAccelEnabled(enabled: Boolean) {
        _accelEnabled.value = enabled
        if (enabled && accelerometer != null) {
            sensorManager?.registerListener(this, accelerometer, AndroidSensorManager.SENSOR_DELAY_NORMAL)
        } else {
            sensorManager?.unregisterListener(this, accelerometer)
        }
    }

    /**
     * Habilita/deshabilita sensor de luz.
     */
    fun setLightEnabled(enabled: Boolean) {
        _lightEnabled.value = enabled
        if (enabled && lightSensor != null) {
            sensorManager?.registerListener(this, lightSensor, AndroidSensorManager.SENSOR_DELAY_NORMAL)
        } else {
            sensorManager?.unregisterListener(this, lightSensor)
        }
    }

    /**
     * Habilita/deshabilita giroscopio.
     */
    fun setGyroEnabled(enabled: Boolean) {
        _gyroEnabled.value = enabled
        if (enabled && gyroscope != null) {
            sensorManager?.registerListener(this, gyroscope, AndroidSensorManager.SENSOR_DELAY_NORMAL)
        } else {
            sensorManager?.unregisterListener(this, gyroscope)
        }
    }

    /**
     * Limpia recursos.
     */
    fun cleanup() {
        stopListening()
    }

    companion object {
        @Volatile
        private var instance: GameSensorManager? = null

        fun getInstance(context: Context): GameSensorManager {
            return instance ?: synchronized(this) {
                instance ?: GameSensorManager(context).also { instance = it }
            }
        }
    }
}
