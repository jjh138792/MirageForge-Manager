package com.mirageforge.manager.ui.prism

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * 全局陀螺仪倾角状态（归一化到 [-1f, 1f]）：
 * 仅在 Modifier.graphicsLayer / drawWithContent 等绘制阶段读取 .value，
 * 确保 30Hz 传感器采样绝不触发父级 Compose 重组。
 */
val LocalPrismTilt = compositionLocalOf<State<Offset>> {
    mutableStateOf(Offset.Zero)
}

/**
 * 生命周期感知的陀螺仪微视差采样器：
 * - 使用 Sensor.TYPE_ROTATION_VECTOR + 一阶低通滤波 (alpha = 0.14f)
 * - ON_PAUSE 自动注销监听器，后台待机功耗为 0
 * - 缺传感器设备或禁用时静默返回 Offset.Zero
 */
@Composable
fun rememberPrismTiltState(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context, lifecycleOwner, enabled) {
        if (!enabled) {
            tiltState.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

        if (sensorManager == null || sensor == null) {
            tiltState.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var basePitch: Float? = null
        var baseRoll: Float? = null
        var smoothX = 0f
        var smoothY = 0f
        var lastEmitNs = 0L
        var registered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = event.timestamp
                // 约 30Hz 节流，避免高频无意义写入
                if (now - lastEmitNs < 32_000_000L) return
                lastEmitNs = now

                runCatching {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val pitch = orientation[1]
                    val roll = orientation[2]

                    if (basePitch == null || baseRoll == null) {
                        basePitch = pitch
                        baseRoll = roll
                    }

                    val rawX = ((roll - (baseRoll ?: roll)) / 0.55f).coerceIn(-1f, 1f)
                    val rawY = ((pitch - (basePitch ?: pitch)) / 0.55f).coerceIn(-1f, 1f)

                    // 缓慢跟踪新的自然握持基准角，防止长时间偏向一侧
                    baseRoll = (baseRoll ?: roll) * 0.992f + roll * 0.008f
                    basePitch = (basePitch ?: pitch) * 0.992f + pitch * 0.008f

                    smoothX = 0.14f * rawX + 0.86f * smoothX
                    smoothY = 0.14f * rawY + 0.86f * smoothY

                    tiltState.value = Offset(smoothX, smoothY)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            if (!registered) {
                registered = runCatching {
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                }.getOrDefault(false)
            }
        }

        fun unregister() {
            if (registered) {
                runCatching { sensorManager.unregisterListener(listener) }
                registered = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
            tiltState.value = Offset.Zero
        }
    }

    return tiltState
}
