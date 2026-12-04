package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ControlMode
import com.example.model.ControllerProfile
import com.example.model.GameEntry
import com.example.model.GamingMode

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val versionName: String,
    val isCategoryGame: Boolean,
    val isManuallyAdded: Boolean,
    val isFavorite: Boolean,
    val supportsNativeController: Boolean,
    val preferredModeName: String,
    val activeProfileId: String?,
    val lastPlayedAt: Long?,
    val playCount: Int,
    val canLaunch: Boolean,
    val targetSdkVersion: Int
) {
    fun toDomain(): GameEntry = GameEntry(
        packageName = packageName,
        displayName = displayName,
        versionName = versionName,
        isCategoryGame = isCategoryGame,
        isManuallyAdded = isManuallyAdded,
        isFavorite = isFavorite,
        supportsNativeController = supportsNativeController,
        preferredMode = runCatching { ControlMode.valueOf(preferredModeName) }
            .getOrDefault(ControlMode.TOUCH_MAPPING),
        activeProfileId = activeProfileId,
        lastPlayedAt = lastPlayedAt,
        playCount = playCount,
        canLaunch = canLaunch,
        targetSdkVersion = targetSdkVersion
    )

    companion object {
        fun fromDomain(entry: GameEntry): GameEntity = GameEntity(
            packageName = entry.packageName,
            displayName = entry.displayName,
            versionName = entry.versionName,
            isCategoryGame = entry.isCategoryGame,
            isManuallyAdded = entry.isManuallyAdded,
            isFavorite = entry.isFavorite,
            supportsNativeController = entry.supportsNativeController,
            preferredModeName = entry.preferredMode.name,
            activeProfileId = entry.activeProfileId,
            lastPlayedAt = entry.lastPlayedAt,
            playCount = entry.playCount,
            canLaunch = entry.canLaunch,
            targetSdkVersion = entry.targetSdkVersion
        )
    }
}

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val packageName: String?,
    val gameName: String?,
    val controlModeName: String,
    val gamingModeName: String,
    val globalOpacity: Float,
    val buttonSpacingScale: Float,
    val isActiveForGame: Boolean,
    val isBuiltInPreset: Boolean,
    val buttonsJson: String,
    val updatedAt: Long
) {
    fun toDomain(): ControllerProfile = ControllerProfile(
        id = id,
        name = name,
        packageName = packageName,
        gameName = gameName,
        controlMode = runCatching { ControlMode.valueOf(controlModeName) }
            .getOrDefault(ControlMode.TOUCH_MAPPING),
        gamingMode = runCatching { GamingMode.valueOf(gamingModeName) }
            .getOrDefault(GamingMode.CUSTOM),
        globalOpacity = globalOpacity,
        buttonSpacingScale = buttonSpacingScale,
        isActiveForGame = isActiveForGame,
        isBuiltInPreset = isBuiltInPreset,
        buttons = ProfileJsonCodec.buttonsFromJson(buttonsJson),
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(profile: ControllerProfile): ProfileEntity = ProfileEntity(
            id = profile.id,
            name = profile.name,
            packageName = profile.packageName,
            gameName = profile.gameName,
            controlModeName = profile.controlMode.name,
            gamingModeName = profile.gamingMode.name,
            globalOpacity = profile.globalOpacity,
            buttonSpacingScale = profile.buttonSpacingScale,
            isActiveForGame = profile.isActiveForGame,
            isBuiltInPreset = profile.isBuiltInPreset,
            buttonsJson = ProfileJsonCodec.buttonsToJson(profile.buttons),
            updatedAt = profile.updatedAt
        )
    }
}
