package com.example.platform

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.InputDevice
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.example.model.CompatibilityState
import com.example.model.ControlMode
import com.example.model.DevicePermissionSnapshot
import com.example.model.FeatureCompatibilityItem
import com.example.model.GameCompatibilityReport
import com.example.model.GameEntry

object PermissionInspector {

    fun captureSnapshot(context: Context): DevicePermissionSnapshot {
        val canDrawOverlays = Settings.canDrawOverlays(context)
        val isA11yEnabled = isAccessibilityServiceEnabled(context)
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val imeId = ComponentName(context, PulseDeckGamepadImeService::class.java).flattenToShortString()
        val imeEnabled = imm?.enabledInputMethodList?.any {
            it.packageName == context.packageName || it.id == imeId
        } == true
        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ) ?: ""
        val imeSelected = defaultIme.contains(context.packageName)

        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        return DevicePermissionSnapshot(
            androidApiLevel = Build.VERSION.SDK_INT,
            androidVersionRelease = Build.VERSION.RELEASE ?: "Unknown",
            canDrawOverlays = canDrawOverlays,
            isAccessibilityEnabled = isA11yEnabled,
            isGamepadImeEnabled = imeEnabled,
            isGamepadImeSelected = imeSelected,
            hasNotificationPermission = hasNotif,
            connectedPhysicalGamepads = getConnectedPhysicalGamepads()
        )
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (PulseDeckAccessibilityService.instance != null) return true
        val expectedComponent = ComponentName(context, PulseDeckAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':').any { entry ->
            ComponentName.unflattenFromString(entry) == expectedComponent
        }
    }

    fun getConnectedPhysicalGamepads(): List<String> {
        val names = mutableListOf<String>()
        for (id in InputDevice.getDeviceIds()) {
            val device = InputDevice.getDevice(id) ?: continue
            if (device.isVirtual) continue
            val sources = device.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (isGamepad) {
                names.add(device.name ?: "Controller #$id")
            }
        }
        return names
    }

    fun buildGameCompatibilityReport(
        game: GameEntry,
        snapshot: DevicePermissionSnapshot
    ): GameCompatibilityReport {
        val launchItem = if (game.canLaunch) {
            FeatureCompatibilityItem(
                title = "Game Launch",
                state = CompatibilityState.SUPPORTED,
                summary = "Launcher activity resolved cleanly via Android PackageManager."
            )
        } else {
            FeatureCompatibilityItem(
                title = "Game Launch",
                state = CompatibilityState.UNSUPPORTED,
                summary = "This package has no exported launcher activity for direct launching.",
                alternativeOrAction = "Open the game from your device home screen and summon the floating overlay pill."
            )
        }

        val overlayItem = if (snapshot.canDrawOverlays) {
            FeatureCompatibilityItem(
                title = "Floating Overlay",
                state = CompatibilityState.SUPPORTED,
                summary = "Display over other apps is granted. Controller HUD can float above ${game.displayName}."
            )
        } else {
            FeatureCompatibilityItem(
                title = "Floating Overlay",
                state = CompatibilityState.NEEDS_PERMISSION,
                summary = "Requires 'Display over other apps' (SYSTEM_ALERT_WINDOW) to float controls over games.",
                alternativeOrAction = "Grant overlay permission in Settings or test layouts in the in-app Controller Editor."
            )
        }

        val nativeItem = when {
            game.supportsNativeController && (snapshot.isGamepadImeSelected || snapshot.connectedPhysicalGamepads.isNotEmpty()) -> {
                FeatureCompatibilityItem(
                    title = "Native Controller Mode",
                    state = CompatibilityState.SUPPORTED,
                    summary = "${game.displayName} supports built-in gamepads. Digital gamepad KeyEvents dispatch via PulseDeck Gamepad IME.",
                    alternativeOrAction = if (snapshot.connectedPhysicalGamepads.isEmpty()) {
                        "Note: Non-rooted Android restricts virtual analog stick axis injection across apps; D-Pad/keys work via IME, or connect a Bluetooth controller for full analog axes."
                    } else null
                )
            }
            game.supportsNativeController -> {
                FeatureCompatibilityItem(
                    title = "Native Controller Mode",
                    state = CompatibilityState.NEEDS_PERMISSION,
                    summary = "${game.displayName} supports native controllers, but PulseDeck Gamepad IME is not active yet.",
                    alternativeOrAction = "Enable & select PulseDeck Gamepad Input in Keyboard Settings, or switch this game to Touch Mapping Mode."
                )
            }
            else -> {
                FeatureCompatibilityItem(
                    title = "Native Controller Mode",
                    state = CompatibilityState.LIMITED,
                    summary = "${game.displayName} does not advertise native gamepad support (common in mobile shooters/MOBAs).",
                    alternativeOrAction = "Use Touch Mapping Mode to bind buttons directly to on-screen HUD coordinates."
                )
            }
        }

        val touchItem = when {
            snapshot.isAccessibilityEnabled -> {
                FeatureCompatibilityItem(
                    title = "Touch Mapping Mode",
                    state = CompatibilityState.SUPPORTED,
                    summary = "Accessibility gesture engine active on Android ${snapshot.androidVersionRelease} (API ${snapshot.androidApiLevel})."
                )
            }
            else -> {
                FeatureCompatibilityItem(
                    title = "Touch Mapping Mode",
                    state = CompatibilityState.NEEDS_PERMISSION,
                    summary = "Touch coordinate taps and joystick swipes require enabling PulseDeck Touch Mapping Engine in Accessibility Settings.",
                    alternativeOrAction = if (game.supportsNativeController) {
                        "This game supports Native Controller Mode—you can play using Gamepad IME without Accessibility."
                    } else {
                        "Enable Accessibility Service in Settings so virtual buttons can tap your game's HUD."
                    }
                )
            }
        }

        val reqs = buildList {
            if (!snapshot.canDrawOverlays) add("Display over other apps (Floating Controller)")
            if (game.preferredMode == ControlMode.TOUCH_MAPPING && !snapshot.isAccessibilityEnabled) {
                add("Accessibility Service (Touch Mapping gestures)")
            }
            if (game.preferredMode == ControlMode.NATIVE_CONTROLLER && !snapshot.isGamepadImeSelected) {
                add("PulseDeck Gamepad IME (Native KeyEvents)")
            }
            if (!snapshot.hasNotificationPermission) add("Notifications (Overlay foreground indicator)")
        }

        return GameCompatibilityReport(
            game = game,
            launchCompatibility = launchItem,
            overlayCompatibility = overlayItem,
            nativeControllerCompatibility = nativeItem,
            touchMappingCompatibility = touchItem,
            permissionSummary = reqs
        )
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openInputMethodSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun showInputMethodPicker(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }
}
