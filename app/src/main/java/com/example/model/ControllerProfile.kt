package com.example.model

data class ControllerProfile(
    val id: String,
    val name: String,
    val packageName: String? = null,
    val gameName: String? = null,
    val controlMode: ControlMode = ControlMode.TOUCH_MAPPING,
    val gamingMode: GamingMode = GamingMode.CUSTOM,
    val globalOpacity: Float = 0.85f,
    val buttonSpacingScale: Float = 1.0f,
    val isActiveForGame: Boolean = false,
    val isBuiltInPreset: Boolean = false,
    val buttons: List<ControllerButtonConfig>,
    val updatedAt: Long = System.currentTimeMillis()
)
