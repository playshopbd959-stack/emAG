package com.example.platform

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.KeyEvent
import android.view.WindowManager
import com.example.model.ControlMode
import com.example.model.NativeKeyCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class InputTelemetryEvent(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val mode: ControlMode,
    val label: String,
    val detail: String,
    val dispatchedToSystem: Boolean
)

object PulseDeckInputBridge {

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _telemetry = MutableStateFlow<List<InputTelemetryEvent>>(emptyList())
    val telemetry: StateFlow<List<InputTelemetryEvent>> = _telemetry.asStateFlow()

    private val _activeSimulatedTarget = MutableStateFlow<Pair<Float, Float>?>(null)
    val activeSimulatedTarget: StateFlow<Pair<Float, Float>?> = _activeSimulatedTarget.asStateFlow()

    @Volatile
    var onBeforeTouchDispatch: ((screenPxX: Float, screenPxY: Float, durationMs: Long) -> Unit)? = null

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun clearTelemetry() {
        _telemetry.value = emptyList()
    }

    fun dispatchNativeKey(
        keyCode: Int,
        action: Int = KeyEvent.ACTION_DOWN,
        label: String
    ): Boolean {
        val ime = PulseDeckGamepadImeService.instance
        val sent = ime?.sendGamepadKey(keyCode, action) == true
        val keyName = NativeKeyCatalog.labelForKeyCode(keyCode)
        val actionText = if (action == KeyEvent.ACTION_DOWN) "DOWN" else "UP"
        if (action == KeyEvent.ACTION_DOWN) {
            recordEvent(
                InputTelemetryEvent(
                    mode = ControlMode.NATIVE_CONTROLLER,
                    label = label,
                    detail = if (sent) "IME KeyEvent $keyName ($actionText)" else "Preview $keyName (Enable Gamepad IME)",
                    dispatchedToSystem = sent
                )
            )
        }
        return sent
    }

    fun dispatchNativeTap(keyCode: Int, label: String): Boolean {
        val ime = PulseDeckGamepadImeService.instance
        val sent = if (ime != null) {
            val down = ime.sendGamepadKey(keyCode, KeyEvent.ACTION_DOWN)
            val up = ime.sendGamepadKey(keyCode, KeyEvent.ACTION_UP)
            down && up
        } else {
            false
        }
        val keyName = NativeKeyCatalog.labelForKeyCode(keyCode)
        recordEvent(
            InputTelemetryEvent(
                mode = ControlMode.NATIVE_CONTROLLER,
                label = label,
                detail = if (sent) "Native $keyName dispatched" else "Native $keyName (Test/Preview)",
                dispatchedToSystem = sent
            )
        )
        return sent
    }

    fun dispatchTouchTap(
        context: Context,
        normX: Float,
        normY: Float,
        durationMs: Long = 55L,
        label: String
    ): Boolean {
        val (widthPx, heightPx) = screenDimensionsPx(context)
        val px = (normX.coerceIn(0.01f, 0.99f) * widthPx)
        val py = (normY.coerceIn(0.01f, 0.99f) * heightPx)
        _activeSimulatedTarget.value = normX to normY

        onBeforeTouchDispatch?.invoke(px, py, durationMs + 40L)
        val a11y = PulseDeckAccessibilityService.instance
        val sent = a11y?.dispatchTap(px, py, durationMs) == true
        recordEvent(
            InputTelemetryEvent(
                mode = ControlMode.TOUCH_MAPPING,
                label = label,
                detail = if (sent) {
                    "Touch (${px.toInt()}, ${py.toInt()}) ${durationMs}ms"
                } else {
                    "Target (${(normX * 100).toInt()}%, ${(normY * 100).toInt()}%) Preview"
                },
                dispatchedToSystem = sent
            )
        )
        return sent
    }

    fun dispatchTouchHoldDown(
        context: Context,
        pointerKey: String,
        normX: Float,
        normY: Float,
        label: String
    ): Boolean {
        val (widthPx, heightPx) = screenDimensionsPx(context)
        val px = (normX.coerceIn(0.01f, 0.99f) * widthPx)
        val py = (normY.coerceIn(0.01f, 0.99f) * heightPx)
        _activeSimulatedTarget.value = normX to normY

        onBeforeTouchDispatch?.invoke(px, py, 180L)
        val a11y = PulseDeckAccessibilityService.instance
        val sent = a11y?.dispatchPointerDown(pointerKey, px, py) == true
        recordEvent(
            InputTelemetryEvent(
                mode = ControlMode.TOUCH_MAPPING,
                label = label,
                detail = if (sent) "Hold DOWN (${px.toInt()}, ${py.toInt()})" else "Hold Target (${(normX * 100).toInt()}%, ${(normY * 100).toInt()}%)",
                dispatchedToSystem = sent
            )
        )
        return sent
    }

    fun dispatchTouchHoldUp(pointerKey: String) {
        PulseDeckAccessibilityService.instance?.dispatchPointerUp(pointerKey)
    }

    fun dispatchTouchJoystick(
        context: Context,
        pointerKey: String,
        centerNormX: Float,
        centerNormY: Float,
        dx: Float,
        dy: Float,
        sensitivity: Float,
        isReleased: Boolean,
        label: String
    ): Boolean {
        val a11y = PulseDeckAccessibilityService.instance
        if (isReleased) {
            a11y?.dispatchPointerUp(pointerKey)
            return true
        }
        val (widthPx, heightPx) = screenDimensionsPx(context)
        val startX = centerNormX.coerceIn(0.05f, 0.95f) * widthPx
        val startY = centerNormY.coerceIn(0.05f, 0.95f) * heightPx
        val radiusPx = 110f * sensitivity.coerceIn(0.4f, 2.2f)
        val endX = (startX + dx * radiusPx).coerceIn(10f, widthPx - 10f)
        val endY = (startY + dy * radiusPx).coerceIn(10f, heightPx - 10f)

        _activeSimulatedTarget.value = (endX / widthPx) to (endY / heightPx)
        onBeforeTouchDispatch?.invoke(endX, endY, 120L)

        val sent = a11y?.dispatchPointerMove(pointerKey, endX, endY) == true
        recordEvent(
            InputTelemetryEvent(
                mode = ControlMode.TOUCH_MAPPING,
                label = label,
                detail = if (sent) {
                    "Stick -> (${endX.toInt()}, ${endY.toInt()})"
                } else {
                    "Stick vector (${"%.2f".format(dx)}, ${"%.2f".format(dy)})"
                },
                dispatchedToSystem = sent
            )
        )
        return sent
    }

    fun clearSimulatedTarget() {
        _activeSimulatedTarget.value = null
    }

    private fun recordEvent(event: InputTelemetryEvent) {
        _telemetry.update { current ->
            (listOf(event) + current).take(20)
        }
    }

    fun screenDimensionsPx(context: Context): Pair<Float, Float> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width().toFloat() to bounds.height().toFloat()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels.toFloat() to metrics.heightPixels.toFloat()
        }
    }
}
