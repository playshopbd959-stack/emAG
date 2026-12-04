package com.example.model

import android.view.KeyEvent

enum class ControlType(val defaultLabel: String, val isJoystick: Boolean = false, val isDPad: Boolean = false) {
    JOYSTICK_LEFT("L-Stick", isJoystick = true),
    JOYSTICK_RIGHT("R-Stick", isJoystick = true),
    DPAD("D-Pad", isDPad = true),
    TRIGGER_L("L"),
    TRIGGER_R("R"),
    BUTTON_A("A"),
    BUTTON_B("B"),
    BUTTON_X("X"),
    BUTTON_Y("Y"),
    BUTTON_Z("Z"),
    ARROW_UP("▲"),
    ARROW_DOWN("▼"),
    ARROW_LEFT("◀"),
    ARROW_RIGHT("▶"),
    MENU("MENU"),
    PAUSE("PAUSE"),
    CUSTOM_BUTTON("FN")
}

enum class ButtonShape(val label: String) {
    CIRCLE("Circle"),
    PILL("Pill"),
    ROUNDED_SQUARE("Rounded"),
    HEXAGON("Hex")
}

enum class ButtonColorToken(val label: String) {
    CYAN("Neon Cyan"),
    PURPLE("Hyper Purple"),
    EMERALD("Emerald"),
    AMBER("Solar Amber"),
    CRIMSON("Crimson"),
    STEALTH("Carbon Stealth")
}

enum class TouchActionBehavior(val label: String) {
    TAP("Single Tap"),
    HOLD("Hold Touch"),
    REPEAT("Rapid Repeat")
}

data class ControllerButtonConfig(
    val id: String,
    val type: ControlType,
    val label: String,
    val xPercent: Float,
    val yPercent: Float,
    val sizeDp: Float = 56f,
    val opacity: Float = 0.85f,
    val shape: ButtonShape = ButtonShape.CIRCLE,
    val colorToken: ButtonColorToken = ButtonColorToken.CYAN,
    val nativeKeyCode: Int = KeyEvent.KEYCODE_BUTTON_A,
    val nativeActionName: String = "Primary Action",
    val touchTargetXPercent: Float = xPercent,
    val touchTargetYPercent: Float = yPercent,
    val touchBehavior: TouchActionBehavior = TouchActionBehavior.TAP,
    val repeatIntervalMs: Long = 140L,
    val joystickSensitivity: Float = 1.0f,
    val joystickDeadzone: Float = 0.14f
)

data class NativeKeyOption(
    val keyCode: Int,
    val codeLabel: String,
    val actionTitle: String
)

object NativeKeyCatalog {
    val options: List<NativeKeyOption> = listOf(
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_A, "BUTTON_A", "A / Jump / Confirm"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_B, "BUTTON_B", "B / Sneak / Back"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_X, "BUTTON_X", "X / Inventory / Reload"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_Y, "BUTTON_Y", "Y / Interact / Craft"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_Z, "BUTTON_Z", "Z / Special Action"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_L1, "BUTTON_L1", "L / Left Bumper / Use"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_R1, "BUTTON_R1", "R / Right Bumper / Attack"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_L2, "BUTTON_L2", "L2 / Left Trigger"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_R2, "BUTTON_R2", "R2 / Right Trigger"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_START, "BUTTON_START", "Menu / Pause"),
        NativeKeyOption(KeyEvent.KEYCODE_BUTTON_SELECT, "BUTTON_SELECT", "Select / Map"),
        NativeKeyOption(KeyEvent.KEYCODE_DPAD_UP, "DPAD_UP", "D-Pad Up"),
        NativeKeyOption(KeyEvent.KEYCODE_DPAD_DOWN, "DPAD_DOWN", "D-Pad Down"),
        NativeKeyOption(KeyEvent.KEYCODE_DPAD_LEFT, "DPAD_LEFT", "D-Pad Left"),
        NativeKeyOption(KeyEvent.KEYCODE_DPAD_RIGHT, "DPAD_RIGHT", "D-Pad Right"),
        NativeKeyOption(KeyEvent.KEYCODE_SPACE, "SPACE", "Keyboard Space"),
        NativeKeyOption(KeyEvent.KEYCODE_SHIFT_LEFT, "SHIFT", "Keyboard Shift")
    )

    fun labelForKeyCode(keyCode: Int): String =
        options.firstOrNull { it.keyCode == keyCode }?.codeLabel ?: KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
}
