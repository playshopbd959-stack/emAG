package com.example.platform

import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class PulseDeckGamepadImeService : InputMethodService() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    override fun onEvaluateInputViewShown(): Boolean {
        val info = currentInputEditorInfo
        // Do not pop up a soft keyboard bar over full-screen games (TYPE_NULL),
        // keeping the screen unobstructed while still forwarding KeyEvents.
        return info != null && info.inputType != InputType.TYPE_NULL
    }

    override fun onCreateInputView(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF0E1019.toInt())
            val padH = (16 * resources.displayMetrics.density).toInt()
            val padV = (10 * resources.displayMetrics.density).toInt()
            setPadding(padH, padV, padH, padV)
        }

        val status = TextView(this).apply {
            text = "PulseDeck Gamepad Input Active"
            setTextColor(0xFF00F0FF.toInt())
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val switchBtn = Button(this).apply {
            text = "Switch Keyboard"
            setTextColor(0xFFF8FAFC.toInt())
            setBackgroundColor(0xFF1D2133.toInt())
            setOnClickListener {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }
        }

        container.addView(status)
        container.addView(switchBtn)
        return container
    }

    fun sendGamepadKey(keyCode: Int, action: Int): Boolean {
        val ic = currentInputConnection ?: return false
        val now = SystemClock.uptimeMillis()
        val event = KeyEvent(
            now,
            now,
            action,
            keyCode,
            0,
            0,
            KeyCharacterMap.VIRTUAL_KEYBOARD,
            0,
            KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
            InputDevice.SOURCE_GAMEPAD
        )
        return ic.sendKeyEvent(event)
    }

    companion object {
        @Volatile
        var instance: PulseDeckGamepadImeService? = null
            private set
    }
}
