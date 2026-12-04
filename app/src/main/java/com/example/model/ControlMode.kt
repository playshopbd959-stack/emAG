package com.example.model

enum class ControlMode(
    val displayName: String,
    val shortBadge: String,
    val description: String
) {
    NATIVE_CONTROLLER(
        displayName = "Native Controller",
        shortBadge = "NATIVE",
        description = "Sends real Android gamepad key events directly to games with built-in controller support—no manual screen coordinates needed."
    ),
    TOUCH_MAPPING(
        displayName = "Touch Mapping",
        shortBadge = "TOUCH MAP",
        description = "Maps virtual controller buttons and joysticks to custom screen touch positions via Accessibility gesture dispatch."
    )
}
