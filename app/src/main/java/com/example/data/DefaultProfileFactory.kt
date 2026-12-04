package com.example.data

import android.view.KeyEvent
import com.example.model.ButtonColorToken
import com.example.model.ButtonShape
import com.example.model.ControlMode
import com.example.model.ControlType
import com.example.model.ControllerButtonConfig
import com.example.model.ControllerProfile
import com.example.model.GameEntry
import com.example.model.GamingMode
import java.util.UUID

object DefaultProfileFactory {

    fun builtInPresets(): List<ControllerProfile> = listOf(
        createModeProfile(
            id = "preset_minecraft_native",
            name = "Minecraft Native Handheld",
            gamingMode = GamingMode.MINECRAFT,
            controlMode = ControlMode.NATIVE_CONTROLLER,
            packageName = "com.mojang.minecraftpe",
            gameName = "Minecraft",
            isBuiltIn = true
        ),
        createModeProfile(
            id = "preset_roblox_native",
            name = "Roblox Native Pad",
            gamingMode = GamingMode.CUSTOM,
            controlMode = ControlMode.NATIVE_CONTROLLER,
            packageName = "com.roblox.client",
            gameName = "Roblox",
            isBuiltIn = true
        ),
        createModeProfile(
            id = "preset_freefire_br",
            name = "Free Fire Touch Pro",
            gamingMode = GamingMode.BATTLE_ROYALE,
            controlMode = ControlMode.TOUCH_MAPPING,
            packageName = "com.dts.freefireth",
            gameName = "Free Fire",
            isBuiltIn = true
        ),
        createModeProfile(
            id = "preset_pubg_br",
            name = "PUBG Tactical Touch",
            gamingMode = GamingMode.BATTLE_ROYALE,
            controlMode = ControlMode.TOUCH_MAPPING,
            packageName = "com.tencent.ig",
            gameName = "PUBG Mobile",
            isBuiltIn = true
        ),
        createModeProfile(
            id = "preset_fps_mode",
            name = "FPS Tactical Layout",
            gamingMode = GamingMode.FPS,
            controlMode = ControlMode.TOUCH_MAPPING,
            isBuiltIn = true
        ),
        createModeProfile(
            id = "preset_racing_mode",
            name = "Racing Native & Trigger",
            gamingMode = GamingMode.RACING,
            controlMode = ControlMode.NATIVE_CONTROLLER,
            isBuiltIn = true
        ),
        createModeProfile(
            id = "preset_moba_mode",
            name = "MOBA 4-Skill Layout",
            gamingMode = GamingMode.MOBA,
            controlMode = ControlMode.TOUCH_MAPPING,
            isBuiltIn = true
        ),
        createModeProfile(
            id = "preset_emulator_mode",
            name = "Emulator Classic Console",
            gamingMode = GamingMode.EMULATOR,
            controlMode = ControlMode.NATIVE_CONTROLLER,
            isBuiltIn = true
        )
    )

    fun createAutoProfileForGame(game: GameEntry): ControllerProfile {
        val pkgLower = game.packageName.lowercase()
        val gamingMode = when {
            pkgLower.contains("minecraft") -> GamingMode.MINECRAFT
            pkgLower.contains("freefire") || pkgLower.contains("pubg") || pkgLower.contains("fortnite") -> GamingMode.BATTLE_ROYALE
            pkgLower.contains("callofduty") || pkgLower.contains("standoff") || pkgLower.contains("valorant") -> GamingMode.FPS
            pkgLower.contains("asphalt") || pkgLower.contains("racing") || pkgLower.contains("kart") || pkgLower.contains("horizon") -> GamingMode.RACING
            pkgLower.contains("mobile.legends") || pkgLower.contains("wildrift") || pkgLower.contains("brawlstars") -> GamingMode.MOBA
            pkgLower.contains("ppsspp") || pkgLower.contains("dolphin") || pkgLower.contains("retroarch") ||
                pkgLower.contains("duckstation") || pkgLower.contains("aethersx2") || pkgLower.contains("citra") -> GamingMode.EMULATOR
            else -> if (game.supportsNativeController) GamingMode.EMULATOR else GamingMode.CUSTOM
        }

        val mode = if (game.supportsNativeController) {
            ControlMode.NATIVE_CONTROLLER
        } else {
            gamingMode.recommendedControlMode
        }

        return createModeProfile(
            id = UUID.randomUUID().toString(),
            name = "${game.displayName} ${if (mode == ControlMode.NATIVE_CONTROLLER) "Native" else "Touch"}",
            gamingMode = gamingMode,
            controlMode = mode,
            packageName = game.packageName,
            gameName = game.displayName,
            isBuiltIn = false,
            isActiveForGame = true
        )
    }

    fun createModeProfile(
        id: String = UUID.randomUUID().toString(),
        name: String,
        gamingMode: GamingMode,
        controlMode: ControlMode = gamingMode.recommendedControlMode,
        packageName: String? = null,
        gameName: String? = null,
        isBuiltIn: Boolean = false,
        isActiveForGame: Boolean = false
    ): ControllerProfile {
        return ControllerProfile(
            id = id,
            name = name,
            packageName = packageName,
            gameName = gameName,
            controlMode = controlMode,
            gamingMode = gamingMode,
            globalOpacity = 0.85f,
            buttonSpacingScale = 1.0f,
            isActiveForGame = isActiveForGame,
            isBuiltInPreset = isBuiltIn,
            buttons = buttonsForMode(gamingMode)
        )
    }

    fun buttonsForMode(mode: GamingMode): List<ControllerButtonConfig> = when (mode) {
        GamingMode.MINECRAFT -> minecraftButtons()
        GamingMode.BATTLE_ROYALE -> battleRoyaleButtons()
        GamingMode.FPS -> fpsButtons()
        GamingMode.RACING -> racingButtons()
        GamingMode.MOBA -> mobaButtons()
        GamingMode.EMULATOR -> emulatorButtons()
        GamingMode.CUSTOM -> customButtons()
    }

    private fun minecraftButtons(): List<ControllerButtonConfig> = listOf(
        ControllerButtonConfig(
            id = "mc_l", type = ControlType.TRIGGER_L, label = "L",
            xPercent = 0.11f, yPercent = 0.16f, sizeDp = 56f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
            nativeActionName = "Use / Place", touchTargetXPercent = 0.18f, touchTargetYPercent = 0.25f
        ),
        ControllerButtonConfig(
            id = "mc_lstick", type = ControlType.JOYSTICK_LEFT, label = "MOVE",
            xPercent = 0.14f, yPercent = 0.56f, sizeDp = 104f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            nativeActionName = "Movement", touchTargetXPercent = 0.16f, touchTargetYPercent = 0.72f
        ),
        ControllerButtonConfig(
            id = "mc_dpad", type = ControlType.DPAD, label = "D-PAD",
            xPercent = 0.27f, yPercent = 0.78f, sizeDp = 88f, shape = ButtonShape.ROUNDED_SQUARE,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_DPAD_UP,
            nativeActionName = "Hotbar / Nav", touchTargetXPercent = 0.50f, touchTargetYPercent = 0.90f
        ),
        ControllerButtonConfig(
            id = "mc_menu", type = ControlType.MENU, label = "MENU",
            xPercent = 0.43f, yPercent = 0.15f, sizeDp = 44f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_START,
            nativeActionName = "Pause / Settings", touchTargetXPercent = 0.50f, touchTargetYPercent = 0.08f
        ),
        ControllerButtonConfig(
            id = "mc_pause", type = ControlType.PAUSE, label = "MAP",
            xPercent = 0.57f, yPercent = 0.15f, sizeDp = 44f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT,
            nativeActionName = "Chat / View", touchTargetXPercent = 0.58f, touchTargetYPercent = 0.08f
        ),
        ControllerButtonConfig(
            id = "mc_r", type = ControlType.TRIGGER_R, label = "R",
            xPercent = 0.89f, yPercent = 0.16f, sizeDp = 56f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.PURPLE, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_R1,
            nativeActionName = "Mine / Attack", touchTargetXPercent = 0.82f, touchTargetYPercent = 0.25f
        ),
        ControllerButtonConfig(
            id = "mc_rstick", type = ControlType.JOYSTICK_RIGHT, label = "LOOK",
            xPercent = 0.71f, yPercent = 0.76f, sizeDp = 96f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.PURPLE, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_THUMBR,
            nativeActionName = "Camera / Look", touchTargetXPercent = 0.72f, touchTargetYPercent = 0.50f
        ),
        ControllerButtonConfig(
            id = "mc_y", type = ControlType.BUTTON_Y, label = "Y",
            xPercent = 0.86f, yPercent = 0.40f, sizeDp = 52f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.AMBER, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_Y,
            nativeActionName = "Interact / Craft", touchTargetXPercent = 0.85f, touchTargetYPercent = 0.42f
        ),
        ControllerButtonConfig(
            id = "mc_x", type = ControlType.BUTTON_X, label = "X",
            xPercent = 0.78f, yPercent = 0.53f, sizeDp = 52f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_X,
            nativeActionName = "Inventory", touchTargetXPercent = 0.76f, touchTargetYPercent = 0.90f
        ),
        ControllerButtonConfig(
            id = "mc_b", type = ControlType.BUTTON_B, label = "B",
            xPercent = 0.93f, yPercent = 0.53f, sizeDp = 52f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CRIMSON, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_B,
            nativeActionName = "Sneak / Drop", touchTargetXPercent = 0.90f, touchTargetYPercent = 0.65f
        ),
        ControllerButtonConfig(
            id = "mc_a", type = ControlType.BUTTON_A, label = "A",
            xPercent = 0.86f, yPercent = 0.66f, sizeDp = 56f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.EMERALD, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_A,
            nativeActionName = "Jump", touchTargetXPercent = 0.88f, touchTargetYPercent = 0.80f
        )
    )

    private fun battleRoyaleButtons(): List<ControllerButtonConfig> = listOf(
        ControllerButtonConfig(
            id = "br_l", type = ControlType.TRIGGER_L, label = "SCOPE",
            xPercent = 0.11f, yPercent = 0.18f, sizeDp = 58f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
            nativeActionName = "Aim / Scope", touchTargetXPercent = 0.91f, touchTargetYPercent = 0.42f
        ),
        ControllerButtonConfig(
            id = "br_lstick", type = ControlType.JOYSTICK_LEFT, label = "MOVE",
            xPercent = 0.15f, yPercent = 0.64f, sizeDp = 108f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            nativeActionName = "Sprint / Move", touchTargetXPercent = 0.16f, touchTargetYPercent = 0.72f
        ),
        ControllerButtonConfig(
            id = "br_custom_gloo", type = ControlType.CUSTOM_BUTTON, label = "WALL",
            xPercent = 0.28f, yPercent = 0.82f, sizeDp = 48f, shape = ButtonShape.HEXAGON,
            colorToken = ButtonColorToken.AMBER, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_L2,
            nativeActionName = "Gloo / Shield", touchTargetXPercent = 0.22f, touchTargetYPercent = 0.85f
        ),
        ControllerButtonConfig(
            id = "br_menu", type = ControlType.MENU, label = "BAG",
            xPercent = 0.43f, yPercent = 0.14f, sizeDp = 44f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT,
            nativeActionName = "Backpack", touchTargetXPercent = 0.11f, touchTargetYPercent = 0.84f
        ),
        ControllerButtonConfig(
            id = "br_pause", type = ControlType.PAUSE, label = "PAUSE",
            xPercent = 0.57f, yPercent = 0.14f, sizeDp = 44f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_START,
            nativeActionName = "Settings", touchTargetXPercent = 0.94f, touchTargetYPercent = 0.08f
        ),
        ControllerButtonConfig(
            id = "br_r", type = ControlType.TRIGGER_R, label = "FIRE",
            xPercent = 0.89f, yPercent = 0.18f, sizeDp = 62f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.CRIMSON, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_R1,
            nativeActionName = "Fire Weapon", touchTargetXPercent = 0.84f, touchTargetYPercent = 0.68f
        ),
        ControllerButtonConfig(
            id = "br_y", type = ControlType.BUTTON_Y, label = "Y",
            xPercent = 0.85f, yPercent = 0.42f, sizeDp = 50f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.AMBER, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_Y,
            nativeActionName = "Interact / Loot", touchTargetXPercent = 0.68f, touchTargetYPercent = 0.55f
        ),
        ControllerButtonConfig(
            id = "br_x", type = ControlType.BUTTON_X, label = "X",
            xPercent = 0.76f, yPercent = 0.56f, sizeDp = 50f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_X,
            nativeActionName = "Reload", touchTargetXPercent = 0.88f, touchTargetYPercent = 0.14f
        ),
        ControllerButtonConfig(
            id = "br_b", type = ControlType.BUTTON_B, label = "B",
            xPercent = 0.93f, yPercent = 0.56f, sizeDp = 50f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.PURPLE, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_B,
            nativeActionName = "Crouch", touchTargetXPercent = 0.82f, touchTargetYPercent = 0.88f
        ),
        ControllerButtonConfig(
            id = "br_a", type = ControlType.BUTTON_A, label = "A",
            xPercent = 0.85f, yPercent = 0.70f, sizeDp = 54f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.EMERALD, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_A,
            nativeActionName = "Jump", touchTargetXPercent = 0.92f, touchTargetYPercent = 0.72f
        ),
        ControllerButtonConfig(
            id = "br_z", type = ControlType.BUTTON_Z, label = "Z",
            xPercent = 0.75f, yPercent = 0.78f, sizeDp = 46f, shape = ButtonShape.ROUNDED_SQUARE,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_Z,
            nativeActionName = "Prone", touchTargetXPercent = 0.74f, touchTargetYPercent = 0.90f
        )
    )

    private fun fpsButtons(): List<ControllerButtonConfig> = listOf(
        ControllerButtonConfig(
            id = "fps_l", type = ControlType.TRIGGER_L, label = "ADS",
            xPercent = 0.11f, yPercent = 0.17f, sizeDp = 58f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
            nativeActionName = "Aim Down Sight", touchTargetXPercent = 0.14f, touchTargetYPercent = 0.35f
        ),
        ControllerButtonConfig(
            id = "fps_lstick", type = ControlType.JOYSTICK_LEFT, label = "MOVE",
            xPercent = 0.15f, yPercent = 0.63f, sizeDp = 108f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeActionName = "Strafe / Move",
            touchTargetXPercent = 0.16f, touchTargetYPercent = 0.72f
        ),
        ControllerButtonConfig(
            id = "fps_r", type = ControlType.TRIGGER_R, label = "FIRE",
            xPercent = 0.89f, yPercent = 0.17f, sizeDp = 62f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.CRIMSON, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_R1,
            nativeActionName = "Shoot", touchTargetXPercent = 0.85f, touchTargetYPercent = 0.65f
        ),
        ControllerButtonConfig(
            id = "fps_rstick", type = ControlType.JOYSTICK_RIGHT, label = "AIM",
            xPercent = 0.72f, yPercent = 0.74f, sizeDp = 94f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.PURPLE, nativeActionName = "Aim Camera",
            touchTargetXPercent = 0.68f, touchTargetYPercent = 0.45f
        ),
        ControllerButtonConfig(
            id = "fps_a", type = ControlType.BUTTON_A, label = "A",
            xPercent = 0.87f, yPercent = 0.68f, sizeDp = 52f, colorToken = ButtonColorToken.EMERALD,
            nativeKeyCode = KeyEvent.KEYCODE_BUTTON_A, nativeActionName = "Jump",
            touchTargetXPercent = 0.93f, touchTargetYPercent = 0.76f
        ),
        ControllerButtonConfig(
            id = "fps_b", type = ControlType.BUTTON_B, label = "B",
            xPercent = 0.93f, yPercent = 0.52f, sizeDp = 50f, colorToken = ButtonColorToken.PURPLE,
            nativeKeyCode = KeyEvent.KEYCODE_BUTTON_B, nativeActionName = "Slide / Crouch",
            touchTargetXPercent = 0.84f, touchTargetYPercent = 0.88f
        ),
        ControllerButtonConfig(
            id = "fps_x", type = ControlType.BUTTON_X, label = "X",
            xPercent = 0.79f, yPercent = 0.52f, sizeDp = 50f, colorToken = ButtonColorToken.CYAN,
            nativeKeyCode = KeyEvent.KEYCODE_BUTTON_X, nativeActionName = "Reload",
            touchTargetXPercent = 0.78f, touchTargetYPercent = 0.40f
        ),
        ControllerButtonConfig(
            id = "fps_y", type = ControlType.BUTTON_Y, label = "Y",
            xPercent = 0.87f, yPercent = 0.39f, sizeDp = 50f, colorToken = ButtonColorToken.AMBER,
            nativeKeyCode = KeyEvent.KEYCODE_BUTTON_Y, nativeActionName = "Swap Weapon",
            touchTargetXPercent = 0.52f, touchTargetYPercent = 0.88f
        ),
        ControllerButtonConfig(
            id = "fps_menu", type = ControlType.MENU, label = "MENU",
            xPercent = 0.50f, yPercent = 0.14f, sizeDp = 46f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_START,
            nativeActionName = "Pause", touchTargetXPercent = 0.94f, touchTargetYPercent = 0.08f
        )
    )

    private fun racingButtons(): List<ControllerButtonConfig> = listOf(
        ControllerButtonConfig(
            id = "race_left", type = ControlType.ARROW_LEFT, label = "◀",
            xPercent = 0.11f, yPercent = 0.68f, sizeDp = 64f, shape = ButtonShape.ROUNDED_SQUARE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_DPAD_LEFT,
            nativeActionName = "Steer Left", touchTargetXPercent = 0.12f, touchTargetYPercent = 0.72f
        ),
        ControllerButtonConfig(
            id = "race_right", type = ControlType.ARROW_RIGHT, label = "▶",
            xPercent = 0.25f, yPercent = 0.68f, sizeDp = 64f, shape = ButtonShape.ROUNDED_SQUARE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
            nativeActionName = "Steer Right", touchTargetXPercent = 0.26f, touchTargetYPercent = 0.72f
        ),
        ControllerButtonConfig(
            id = "race_l", type = ControlType.TRIGGER_L, label = "BRAKE",
            xPercent = 0.12f, yPercent = 0.24f, sizeDp = 64f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.CRIMSON, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_L2,
            nativeActionName = "Brake / Drift", touchTargetXPercent = 0.15f, touchTargetYPercent = 0.45f
        ),
        ControllerButtonConfig(
            id = "race_r", type = ControlType.TRIGGER_R, label = "GAS",
            xPercent = 0.88f, yPercent = 0.24f, sizeDp = 64f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.EMERALD, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_R2,
            nativeActionName = "Accelerate", touchTargetXPercent = 0.88f, touchTargetYPercent = 0.75f
        ),
        ControllerButtonConfig(
            id = "race_a", type = ControlType.BUTTON_A, label = "NITRO",
            xPercent = 0.86f, yPercent = 0.66f, sizeDp = 66f, shape = ButtonShape.HEXAGON,
            colorToken = ButtonColorToken.PURPLE, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_A,
            nativeActionName = "Nitro Boost", touchTargetXPercent = 0.88f, touchTargetYPercent = 0.46f
        ),
        ControllerButtonConfig(
            id = "race_b", type = ControlType.BUTTON_B, label = "DRIFT",
            xPercent = 0.73f, yPercent = 0.72f, sizeDp = 56f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.AMBER, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_B,
            nativeActionName = "Handbrake", touchTargetXPercent = 0.18f, touchTargetYPercent = 0.80f
        ),
        ControllerButtonConfig(
            id = "race_menu", type = ControlType.MENU, label = "PAUSE",
            xPercent = 0.50f, yPercent = 0.14f, sizeDp = 46f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_START,
            nativeActionName = "Pause", touchTargetXPercent = 0.94f, touchTargetYPercent = 0.08f
        )
    )

    private fun mobaButtons(): List<ControllerButtonConfig> = listOf(
        ControllerButtonConfig(
            id = "moba_lstick", type = ControlType.JOYSTICK_LEFT, label = "MOVE",
            xPercent = 0.14f, yPercent = 0.68f, sizeDp = 108f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeActionName = "Hero Movement",
            touchTargetXPercent = 0.16f, touchTargetYPercent = 0.74f
        ),
        ControllerButtonConfig(
            id = "moba_l", type = ControlType.TRIGGER_L, label = "RECALL",
            xPercent = 0.12f, yPercent = 0.22f, sizeDp = 54f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.EMERALD, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
            nativeActionName = "Recall", touchTargetXPercent = 0.56f, touchTargetYPercent = 0.88f
        ),
        ControllerButtonConfig(
            id = "moba_a", type = ControlType.BUTTON_A, label = "ATK",
            xPercent = 0.89f, yPercent = 0.74f, sizeDp = 64f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CRIMSON, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_A,
            nativeActionName = "Basic Attack", touchTargetXPercent = 0.90f, touchTargetYPercent = 0.82f
        ),
        ControllerButtonConfig(
            id = "moba_x", type = ControlType.BUTTON_X, label = "S1",
            xPercent = 0.74f, yPercent = 0.76f, sizeDp = 54f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_X,
            nativeActionName = "Skill 1", touchTargetXPercent = 0.76f, touchTargetYPercent = 0.82f
        ),
        ControllerButtonConfig(
            id = "moba_y", type = ControlType.BUTTON_Y, label = "S2",
            xPercent = 0.78f, yPercent = 0.54f, sizeDp = 54f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.PURPLE, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_Y,
            nativeActionName = "Skill 2", touchTargetXPercent = 0.82f, touchTargetYPercent = 0.62f
        ),
        ControllerButtonConfig(
            id = "moba_r", type = ControlType.TRIGGER_R, label = "ULT",
            xPercent = 0.89f, yPercent = 0.42f, sizeDp = 58f, shape = ButtonShape.HEXAGON,
            colorToken = ButtonColorToken.AMBER, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_R1,
            nativeActionName = "Ultimate", touchTargetXPercent = 0.91f, touchTargetYPercent = 0.48f
        ),
        ControllerButtonConfig(
            id = "moba_b", type = ControlType.BUTTON_B, label = "SPELL",
            xPercent = 0.66f, yPercent = 0.66f, sizeDp = 48f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_B,
            nativeActionName = "Battle Spell", touchTargetXPercent = 0.66f, touchTargetYPercent = 0.84f
        )
    )

    private fun emulatorButtons(): List<ControllerButtonConfig> = listOf(
        ControllerButtonConfig(
            id = "emu_l", type = ControlType.TRIGGER_L, label = "L",
            xPercent = 0.11f, yPercent = 0.15f, sizeDp = 56f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
            nativeActionName = "L Shoulder", touchTargetXPercent = 0.12f, touchTargetYPercent = 0.18f
        ),
        ControllerButtonConfig(
            id = "emu_dpad", type = ControlType.DPAD, label = "D-PAD",
            xPercent = 0.14f, yPercent = 0.46f, sizeDp = 96f, shape = ButtonShape.ROUNDED_SQUARE,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_DPAD_UP,
            nativeActionName = "D-Pad", touchTargetXPercent = 0.15f, touchTargetYPercent = 0.56f
        ),
        ControllerButtonConfig(
            id = "emu_lstick", type = ControlType.JOYSTICK_LEFT, label = "ANALOG",
            xPercent = 0.25f, yPercent = 0.76f, sizeDp = 88f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeActionName = "Left Analog",
            touchTargetXPercent = 0.24f, touchTargetYPercent = 0.80f
        ),
        ControllerButtonConfig(
            id = "emu_select", type = ControlType.PAUSE, label = "SELECT",
            xPercent = 0.42f, yPercent = 0.84f, sizeDp = 44f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT,
            nativeActionName = "Select", touchTargetXPercent = 0.42f, touchTargetYPercent = 0.88f
        ),
        ControllerButtonConfig(
            id = "emu_start", type = ControlType.MENU, label = "START",
            xPercent = 0.58f, yPercent = 0.84f, sizeDp = 44f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.STEALTH, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_START,
            nativeActionName = "Start", touchTargetXPercent = 0.58f, touchTargetYPercent = 0.88f
        ),
        ControllerButtonConfig(
            id = "emu_r", type = ControlType.TRIGGER_R, label = "R",
            xPercent = 0.89f, yPercent = 0.15f, sizeDp = 56f, shape = ButtonShape.PILL,
            colorToken = ButtonColorToken.PURPLE, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_R1,
            nativeActionName = "R Shoulder", touchTargetXPercent = 0.88f, touchTargetYPercent = 0.18f
        ),
        ControllerButtonConfig(
            id = "emu_y", type = ControlType.BUTTON_Y, label = "Y",
            xPercent = 0.85f, yPercent = 0.40f, sizeDp = 52f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.AMBER, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_Y,
            nativeActionName = "Y Button"
        ),
        ControllerButtonConfig(
            id = "emu_x", type = ControlType.BUTTON_X, label = "X",
            xPercent = 0.77f, yPercent = 0.54f, sizeDp = 52f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CYAN, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_X,
            nativeActionName = "X Button"
        ),
        ControllerButtonConfig(
            id = "emu_b", type = ControlType.BUTTON_B, label = "B",
            xPercent = 0.93f, yPercent = 0.54f, sizeDp = 52f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.CRIMSON, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_B,
            nativeActionName = "B Button"
        ),
        ControllerButtonConfig(
            id = "emu_a", type = ControlType.BUTTON_A, label = "A",
            xPercent = 0.85f, yPercent = 0.68f, sizeDp = 54f, shape = ButtonShape.CIRCLE,
            colorToken = ButtonColorToken.EMERALD, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_A,
            nativeActionName = "A Button"
        ),
        ControllerButtonConfig(
            id = "emu_z", type = ControlType.BUTTON_Z, label = "Z",
            xPercent = 0.74f, yPercent = 0.77f, sizeDp = 46f, shape = ButtonShape.ROUNDED_SQUARE,
            colorToken = ButtonColorToken.PURPLE, nativeKeyCode = KeyEvent.KEYCODE_BUTTON_Z,
            nativeActionName = "Z Trigger"
        )
    )

    private fun customButtons(): List<ControllerButtonConfig> = emulatorButtons().map {
        it.copy(id = "custom_${it.id}")
    }
}
