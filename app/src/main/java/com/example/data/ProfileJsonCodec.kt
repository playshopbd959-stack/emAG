package com.example.data

import com.example.model.ButtonColorToken
import com.example.model.ButtonShape
import com.example.model.ControlMode
import com.example.model.ControlType
import com.example.model.ControllerButtonConfig
import com.example.model.ControllerProfile
import com.example.model.GamingMode
import com.example.model.TouchActionBehavior
import org.json.JSONArray
import org.json.JSONObject

object ProfileJsonCodec {

    private const val BUNDLE_FORMAT_VERSION = 1

    fun buttonsToJson(buttons: List<ControllerButtonConfig>): String {
        val arr = JSONArray()
        buttons.forEach { arr.put(buttonToJsonObject(it)) }
        return arr.toString()
    }

    fun buttonsFromJson(json: String): List<ControllerButtonConfig> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    add(buttonFromJsonObject(arr.getJSONObject(i)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun exportProfileToJson(profile: ControllerProfile): String {
        val root = JSONObject().apply {
            put("pulsedeckFormatVersion", BUNDLE_FORMAT_VERSION)
            put("exportType", "single_profile")
            put("exportedAt", System.currentTimeMillis())
            put("profile", profileToJsonObject(profile))
        }
        return root.toString(2)
    }

    fun importProfileFromJson(rawJson: String): ControllerProfile? {
        return try {
            val root = JSONObject(rawJson)
            val profileObj = if (root.has("profile")) root.getJSONObject("profile") else root
            profileFromJsonObject(profileObj)
        } catch (_: Exception) {
            null
        }
    }

    fun exportBackupToJson(profiles: List<ControllerProfile>): String {
        val arr = JSONArray()
        profiles.forEach { arr.put(profileToJsonObject(it)) }
        val root = JSONObject().apply {
            put("pulsedeckFormatVersion", BUNDLE_FORMAT_VERSION)
            put("exportType", "full_backup")
            put("exportedAt", System.currentTimeMillis())
            put("profileCount", profiles.size)
            put("profiles", arr)
        }
        return root.toString(2)
    }

    fun importBackupFromJson(rawJson: String): List<ControllerProfile> {
        return try {
            val root = JSONObject(rawJson)
            if (root.has("profiles")) {
                val arr = root.getJSONArray("profiles")
                buildList {
                    for (i in 0 until arr.length()) {
                        add(profileFromJsonObject(arr.getJSONObject(i)))
                    }
                }
            } else {
                listOfNotNull(importProfileFromJson(rawJson))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun profileToJsonObject(profile: ControllerProfile): JSONObject {
        val btnArr = JSONArray()
        profile.buttons.forEach { btnArr.put(buttonToJsonObject(it)) }
        return JSONObject().apply {
            put("id", profile.id)
            put("name", profile.name)
            put("packageName", profile.packageName ?: JSONObject.NULL)
            put("gameName", profile.gameName ?: JSONObject.NULL)
            put("controlMode", profile.controlMode.name)
            put("gamingMode", profile.gamingMode.name)
            put("globalOpacity", profile.globalOpacity.toDouble())
            put("buttonSpacingScale", profile.buttonSpacingScale.toDouble())
            put("isActiveForGame", profile.isActiveForGame)
            put("isBuiltInPreset", profile.isBuiltInPreset)
            put("updatedAt", profile.updatedAt)
            put("buttons", btnArr)
        }
    }

    private fun profileFromJsonObject(obj: JSONObject): ControllerProfile {
        val btnArr = obj.optJSONArray("buttons") ?: JSONArray()
        val buttons = buildList {
            for (i in 0 until btnArr.length()) {
                add(buttonFromJsonObject(btnArr.getJSONObject(i)))
            }
        }
        val pkg = obj.optString("packageName").takeIf { it.isNotBlank() && it != "null" }
        val game = obj.optString("gameName").takeIf { it.isNotBlank() && it != "null" }
        return ControllerProfile(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = obj.optString("name", "Imported Profile"),
            packageName = pkg,
            gameName = game,
            controlMode = runCatching {
                ControlMode.valueOf(obj.optString("controlMode", ControlMode.TOUCH_MAPPING.name))
            }.getOrDefault(ControlMode.TOUCH_MAPPING),
            gamingMode = runCatching {
                GamingMode.valueOf(obj.optString("gamingMode", GamingMode.CUSTOM.name))
            }.getOrDefault(GamingMode.CUSTOM),
            globalOpacity = obj.optDouble("globalOpacity", 0.85).toFloat().coerceIn(0.2f, 1.0f),
            buttonSpacingScale = obj.optDouble("buttonSpacingScale", 1.0).toFloat().coerceIn(0.75f, 1.35f),
            isActiveForGame = obj.optBoolean("isActiveForGame", false),
            isBuiltInPreset = false,
            buttons = buttons,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun buttonToJsonObject(btn: ControllerButtonConfig): JSONObject = JSONObject().apply {
        put("id", btn.id)
        put("type", btn.type.name)
        put("label", btn.label)
        put("xPercent", btn.xPercent.toDouble())
        put("yPercent", btn.yPercent.toDouble())
        put("sizeDp", btn.sizeDp.toDouble())
        put("opacity", btn.opacity.toDouble())
        put("shape", btn.shape.name)
        put("colorToken", btn.colorToken.name)
        put("nativeKeyCode", btn.nativeKeyCode)
        put("nativeActionName", btn.nativeActionName)
        put("touchTargetXPercent", btn.touchTargetXPercent.toDouble())
        put("touchTargetYPercent", btn.touchTargetYPercent.toDouble())
        put("touchBehavior", btn.touchBehavior.name)
        put("repeatIntervalMs", btn.repeatIntervalMs)
        put("joystickSensitivity", btn.joystickSensitivity.toDouble())
        put("joystickDeadzone", btn.joystickDeadzone.toDouble())
    }

    private fun buttonFromJsonObject(obj: JSONObject): ControllerButtonConfig {
        val x = obj.optDouble("xPercent", 0.5).toFloat().coerceIn(0.03f, 0.97f)
        val y = obj.optDouble("yPercent", 0.5).toFloat().coerceIn(0.05f, 0.95f)
        return ControllerButtonConfig(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            type = runCatching {
                ControlType.valueOf(obj.optString("type", ControlType.CUSTOM_BUTTON.name))
            }.getOrDefault(ControlType.CUSTOM_BUTTON),
            label = obj.optString("label", "BTN"),
            xPercent = x,
            yPercent = y,
            sizeDp = obj.optDouble("sizeDp", 56.0).toFloat().coerceIn(32f, 140f),
            opacity = obj.optDouble("opacity", 0.85).toFloat().coerceIn(0.15f, 1.0f),
            shape = runCatching {
                ButtonShape.valueOf(obj.optString("shape", ButtonShape.CIRCLE.name))
            }.getOrDefault(ButtonShape.CIRCLE),
            colorToken = runCatching {
                ButtonColorToken.valueOf(obj.optString("colorToken", ButtonColorToken.CYAN.name))
            }.getOrDefault(ButtonColorToken.CYAN),
            nativeKeyCode = obj.optInt("nativeKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_A),
            nativeActionName = obj.optString("nativeActionName", "Action"),
            touchTargetXPercent = obj.optDouble("touchTargetXPercent", x.toDouble()).toFloat().coerceIn(0.02f, 0.98f),
            touchTargetYPercent = obj.optDouble("touchTargetYPercent", y.toDouble()).toFloat().coerceIn(0.02f, 0.98f),
            touchBehavior = runCatching {
                TouchActionBehavior.valueOf(obj.optString("touchBehavior", TouchActionBehavior.TAP.name))
            }.getOrDefault(TouchActionBehavior.TAP),
            repeatIntervalMs = obj.optLong("repeatIntervalMs", 140L).coerceIn(50L, 1000L),
            joystickSensitivity = obj.optDouble("joystickSensitivity", 1.0).toFloat().coerceIn(0.4f, 2.5f),
            joystickDeadzone = obj.optDouble("joystickDeadzone", 0.14).toFloat().coerceIn(0.02f, 0.4f)
        )
    }
}
