package com.example.model

enum class GamingMode(
    val displayName: String,
    val tagline: String,
    val recommendedControlMode: ControlMode
) {
    MINECRAFT(
        displayName = "Minecraft Mode",
        tagline = "Dual sticks, ABXY jump/sneak/craft, L/R place & mine",
        recommendedControlMode = ControlMode.NATIVE_CONTROLLER
    ),
    BATTLE_ROYALE(
        displayName = "Battle Royale",
        tagline = "Left stick move, Fire/Scope triggers, Jump/Crouch/Reload/Prone",
        recommendedControlMode = ControlMode.TOUCH_MAPPING
    ),
    FPS(
        displayName = "FPS Mode",
        tagline = "Fast ADS scope, rapid fire, reload, weapon swap & movement",
        recommendedControlMode = ControlMode.TOUCH_MAPPING
    ),
    RACING(
        displayName = "Racing Mode",
        tagline = "Left steer stick/arrows, L brake, R throttle, Nitro boost",
        recommendedControlMode = ControlMode.NATIVE_CONTROLLER
    ),
    MOBA(
        displayName = "MOBA Mode",
        tagline = "Movement stick, 4 skill pads, basic attack & recall",
        recommendedControlMode = ControlMode.TOUCH_MAPPING
    ),
    EMULATOR(
        displayName = "Emulator Mode",
        tagline = "Classic handheld D-Pad, analog stick, ABXY, L/R & Start/Select",
        recommendedControlMode = ControlMode.NATIVE_CONTROLLER
    ),
    CUSTOM(
        displayName = "Custom Mode",
        tagline = "Start clean or customize any layout freely",
        recommendedControlMode = ControlMode.TOUCH_MAPPING
    )
}
