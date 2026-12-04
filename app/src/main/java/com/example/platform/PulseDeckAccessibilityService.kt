package com.example.platform

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.ConcurrentHashMap

class PulseDeckAccessibilityService : AccessibilityService() {

    private data class PointerGestureState(
        var x: Float,
        var y: Float,
        var inFlight: Boolean = false,
        var pendingMove: Pair<Float, Float>? = null,
        var pendingRelease: Boolean = false,
        var lastStroke: GestureDescription.StrokeDescription? = null
    )

    private val activePointers = ConcurrentHashMap<String, PointerGestureState>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Zero window scraping overhead; service exists strictly for Touch Mapping gesture dispatch
    }

    override fun onInterrupt() {
        activePointers.clear()
    }

    override fun onDestroy() {
        activePointers.clear()
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun dispatchTap(x: Float, y: Float, durationMs: Long = 45L): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(20L, 1000L))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun dispatchSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 120L
    ): Boolean {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(25L, 800L))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun dispatchPointerDown(pointerKey: String, x: Float, y: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return dispatchTap(x, y, 70L)
        }
        val state = PointerGestureState(x = x, y = y, inFlight = true)
        activePointers[pointerKey] = state

        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 40L, true)
        state.lastStroke = stroke
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        val ok = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                handleStrokeCompleted(pointerKey, state)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (activePointers[pointerKey] === state) {
                    activePointers.remove(pointerKey)
                }
            }
        }, null)
        if (!ok) {
            activePointers.remove(pointerKey)
        }
        return ok
    }

    fun dispatchPointerMove(pointerKey: String, x: Float, y: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return dispatchSwipe(x, y, x, y, 60L)
        }
        val state = activePointers[pointerKey]
        if (state == null) {
            return dispatchPointerDown(pointerKey, x, y)
        }
        state.pendingMove = x to y
        if (!state.inFlight && state.lastStroke != null) {
            continuePointerTo(pointerKey, state, x, y, keepAlive = true)
        }
        return true
    }

    fun dispatchPointerUp(pointerKey: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val state = activePointers[pointerKey] ?: return
        state.pendingRelease = true
        if (!state.inFlight && state.lastStroke != null) {
            finishPointer(pointerKey, state)
        }
    }

    private fun handleStrokeCompleted(pointerKey: String, state: PointerGestureState) {
        if (activePointers[pointerKey] !== state) return
        state.inFlight = false

        if (state.pendingRelease) {
            finishPointer(pointerKey, state)
            return
        }

        val next = state.pendingMove
        if (next != null) {
            state.pendingMove = null
            continuePointerTo(pointerKey, state, next.first, next.second, keepAlive = true)
        } else {
            // Keep virtual finger pressed while held
            continuePointerTo(pointerKey, state, state.x, state.y, keepAlive = true, durationMs = 120L)
        }
    }

    private fun continuePointerTo(
        pointerKey: String,
        state: PointerGestureState,
        targetX: Float,
        targetY: Float,
        keepAlive: Boolean,
        durationMs: Long = 35L
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val prev = state.lastStroke ?: return
        val path = Path().apply {
            moveTo(state.x, state.y)
            lineTo(targetX, targetY)
        }
        state.x = targetX
        state.y = targetY
        state.inFlight = true
        val nextStroke = try {
            prev.continueStroke(path, 0L, durationMs, keepAlive)
        } catch (_: IllegalStateException) {
            activePointers.remove(pointerKey)
            return
        }
        state.lastStroke = nextStroke

        val gesture = GestureDescription.Builder().addStroke(nextStroke).build()
        val ok = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                handleStrokeCompleted(pointerKey, state)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (activePointers[pointerKey] === state) {
                    activePointers.remove(pointerKey)
                }
            }
        }, null)
        if (!ok) {
            activePointers.remove(pointerKey)
        }
    }

    private fun finishPointer(pointerKey: String, state: PointerGestureState) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            activePointers.remove(pointerKey)
            return
        }
        val prev = state.lastStroke
        activePointers.remove(pointerKey)
        if (prev == null) return

        val path = Path().apply {
            moveTo(state.x, state.y)
            lineTo(state.x, state.y)
        }
        val endStroke = try {
            prev.continueStroke(path, 0L, 20L, false)
        } catch (_: IllegalStateException) {
            return
        }
        val gesture = GestureDescription.Builder().addStroke(endStroke).build()
        dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        var instance: PulseDeckAccessibilityService? = null
            private set
    }
}
