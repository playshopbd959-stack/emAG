package com.example.model

enum class CompatibilityState {
    SUPPORTED,
    NEEDS_PERMISSION,
    LIMITED,
    UNSUPPORTED
}

data class FeatureCompatibilityItem(
    val title: String,
    val state: CompatibilityState,
    val summary: String,
    val alternativeOrAction: String? = null
)

data class DevicePermissionSnapshot(
    val androidApiLevel: Int,
    val androidVersionRelease: String,
    val canDrawOverlays: Boolean,
    val isAccessibilityEnabled: Boolean,
    val isGamepadImeEnabled: Boolean,
    val isGamepadImeSelected: Boolean,
    val hasNotificationPermission: Boolean,
    val connectedPhysicalGamepads: List<String>
)

data class GameCompatibilityReport(
    val game: GameEntry,
    val launchCompatibility: FeatureCompatibilityItem,
    val overlayCompatibility: FeatureCompatibilityItem,
    val nativeControllerCompatibility: FeatureCompatibilityItem,
    val touchMappingCompatibility: FeatureCompatibilityItem,
    val permissionSummary: List<String>
)
