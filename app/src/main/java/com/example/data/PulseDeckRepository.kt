package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.model.ControlMode
import com.example.model.ControllerProfile
import com.example.model.GameEntry
import com.example.model.GamingMode
import com.example.model.InstalledAppCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class PulseDeckRepository(context: Context) {

    private val database = PulseDeckDatabase.getInstance(context)
    private val gameDao = database.gameDao()
    private val profileDao = database.profileDao()
    val gameScanner = GameScanner(context)
    val overlayPreferences = OverlayPreferences(context)

    val gamesFlow: Flow<List<GameEntry>> =
        gameDao.observeAllGames().map { list -> list.map { it.toDomain() } }

    val recentlyPlayedFlow: Flow<List<GameEntry>> =
        gameDao.observeRecentlyPlayed().map { list -> list.map { it.toDomain() } }

    val profilesFlow: Flow<List<ControllerProfile>> =
        profileDao.observeAllProfiles().map { list -> list.map { it.toDomain() } }

    suspend fun initializeAndScanGames() = withContext(Dispatchers.IO) {
        val existingProfiles = profileDao.getAllProfilesSnapshot()
        if (existingProfiles.isEmpty()) {
            val presets = DefaultProfileFactory.builtInPresets()
            profileDao.upsertProfiles(presets.map { ProfileEntity.fromDomain(it) })
        }
        rescanDeviceGames()
    }

    suspend fun rescanDeviceGames(): Int = withContext(Dispatchers.IO) {
        val scanned = gameScanner.scanInstalledGames()
        val existingMap = gameDao.getAllGamesSnapshot().associateBy { it.packageName }

        val merged = mutableListOf<GameEntity>()
        val scannedPkgs = HashSet<String>()

        for (game in scanned) {
            scannedPkgs.add(game.packageName)
            val prev = existingMap[game.packageName]
            if (prev != null) {
                merged.add(
                    prev.copy(
                        displayName = game.displayName,
                        versionName = game.versionName,
                        isCategoryGame = game.isCategoryGame,
                        canLaunch = game.canLaunch,
                        targetSdkVersion = game.targetSdkVersion
                    )
                )
            } else {
                val autoProfile = ensureDefaultProfileForGame(game)
                merged.add(
                    GameEntity.fromDomain(
                        game.copy(activeProfileId = autoProfile.id)
                    )
                )
            }
        }

        // Preserve manually added games if still installed on device
        for (prev in existingMap.values) {
            if (!scannedPkgs.contains(prev.packageName)) {
                if (prev.isManuallyAdded && gameScanner.isPackageInstalled(prev.packageName)) {
                    merged.add(prev)
                } else if (!gameScanner.isPackageInstalled(prev.packageName)) {
                    gameDao.deleteGame(prev.packageName)
                }
            }
        }

        if (merged.isNotEmpty()) {
            gameDao.upsertGames(merged)
        }
        merged.size
    }

    suspend fun ensureDefaultProfileForGame(game: GameEntry): ControllerProfile = withContext(Dispatchers.IO) {
        val existingForPkg = profileDao.getProfilesForPackage(game.packageName)
        if (existingForPkg.isNotEmpty()) {
            val active = existingForPkg.firstOrNull { it.isActiveForGame } ?: existingForPkg.first()
            return@withContext active.toDomain()
        }
        val created = DefaultProfileFactory.createAutoProfileForGame(game)
        profileDao.upsertProfile(ProfileEntity.fromDomain(created))
        created
    }

    suspend fun addManualApp(packageName: String, supportsNativeOverride: Boolean? = null): GameEntry? =
        withContext(Dispatchers.IO) {
            val trimmed = packageName.trim()
            if (trimmed.isEmpty()) return@withContext null
            val inspected = gameScanner.inspectPackage(trimmed) ?: return@withContext null
            val native = supportsNativeOverride ?: inspected.supportsNativeController
            val finalEntry = inspected.copy(
                isManuallyAdded = true,
                supportsNativeController = native,
                preferredMode = if (native) ControlMode.NATIVE_CONTROLLER else ControlMode.TOUCH_MAPPING
            )
            val profile = ensureDefaultProfileForGame(finalEntry)
            val withProfile = finalEntry.copy(activeProfileId = profile.id)
            gameDao.upsertGame(GameEntity.fromDomain(withProfile))
            withProfile
        }

    suspend fun removeGame(packageName: String) = withContext(Dispatchers.IO) {
        gameDao.deleteGame(packageName)
    }

    suspend fun toggleFavorite(packageName: String) = withContext(Dispatchers.IO) {
        val current = gameDao.getGameByPackage(packageName) ?: return@withContext
        gameDao.upsertGame(current.copy(isFavorite = !current.isFavorite))
    }

    suspend fun updateGameModePreference(
        packageName: String,
        supportsNative: Boolean,
        preferredMode: ControlMode
    ) = withContext(Dispatchers.IO) {
        val current = gameDao.getGameByPackage(packageName) ?: return@withContext
        gameDao.upsertGame(
            current.copy(
                supportsNativeController = supportsNative,
                preferredModeName = preferredMode.name
            )
        )
    }

    suspend fun prepareGameLaunch(game: GameEntry): ControllerProfile = withContext(Dispatchers.IO) {
        val existing = game.activeProfileId?.let { profileDao.getProfileById(it)?.toDomain() }
        val profile = existing ?: ensureDefaultProfileForGame(game)

        // Automatic mode detection: prefer Native Controller Mode if the game supports it
        val detectedMode = when {
            game.supportsNativeController && game.preferredMode == ControlMode.NATIVE_CONTROLLER ->
                ControlMode.NATIVE_CONTROLLER
            game.supportsNativeController && profile.controlMode == ControlMode.NATIVE_CONTROLLER ->
                ControlMode.NATIVE_CONTROLLER
            else -> profile.controlMode
        }
        val readyProfile = if (profile.controlMode != detectedMode && game.supportsNativeController && game.preferredMode == ControlMode.NATIVE_CONTROLLER) {
            profile.copy(controlMode = detectedMode).also {
                profileDao.upsertProfile(ProfileEntity.fromDomain(it))
            }
        } else {
            profile
        }

        gameDao.upsertGame(
            GameEntity.fromDomain(
                game.copy(
                    activeProfileId = readyProfile.id,
                    lastPlayedAt = System.currentTimeMillis(),
                    playCount = game.playCount + 1
                )
            )
        )
        overlayPreferences.setActiveOverlayContext(readyProfile.id, game.packageName)
        readyProfile
    }

    suspend fun clearPlayHistory() = withContext(Dispatchers.IO) {
        gameDao.clearPlayHistory()
    }

    suspend fun saveProfile(profile: ControllerProfile) = withContext(Dispatchers.IO) {
        val updated = profile.copy(updatedAt = System.currentTimeMillis())
        profileDao.upsertProfile(ProfileEntity.fromDomain(updated))
    }

    suspend fun setActiveProfileForGame(profile: ControllerProfile) = withContext(Dispatchers.IO) {
        val pkg = profile.packageName
        if (!pkg.isNullOrBlank()) {
            profileDao.clearActiveFlagForPackage(pkg)
            profileDao.upsertProfile(ProfileEntity.fromDomain(profile.copy(isActiveForGame = true, updatedAt = System.currentTimeMillis())))
            gameDao.getGameByPackage(pkg)?.let { g ->
                gameDao.upsertGame(
                    g.copy(
                        activeProfileId = profile.id,
                        preferredModeName = profile.controlMode.name
                    )
                )
            }
        }
        overlayPreferences.setActiveOverlayContext(profile.id, pkg)
    }

    suspend fun duplicateProfile(source: ControllerProfile, newName: String): ControllerProfile =
        withContext(Dispatchers.IO) {
            val copy = source.copy(
                id = UUID.randomUUID().toString(),
                name = newName,
                isBuiltInPreset = false,
                isActiveForGame = false,
                updatedAt = System.currentTimeMillis()
            )
            profileDao.upsertProfile(ProfileEntity.fromDomain(copy))
            copy
        }

    suspend fun renameProfile(profileId: String, newName: String) = withContext(Dispatchers.IO) {
        val entity = profileDao.getProfileById(profileId) ?: return@withContext
        profileDao.upsertProfile(entity.copy(name = newName, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProfile(profileId: String) = withContext(Dispatchers.IO) {
        profileDao.deleteProfileById(profileId)
    }

    suspend fun getProfileById(profileId: String): ControllerProfile? = withContext(Dispatchers.IO) {
        profileDao.getProfileById(profileId)?.toDomain()
    }

    suspend fun getAllProfilesSnapshot(): List<ControllerProfile> = withContext(Dispatchers.IO) {
        profileDao.getAllProfilesSnapshot().map { it.toDomain() }
    }

    suspend fun createNewProfile(
        name: String,
        gamingMode: GamingMode,
        controlMode: ControlMode,
        game: GameEntry?
    ): ControllerProfile = withContext(Dispatchers.IO) {
        val profile = DefaultProfileFactory.createModeProfile(
            name = name,
            gamingMode = gamingMode,
            controlMode = controlMode,
            packageName = game?.packageName,
            gameName = game?.displayName,
            isBuiltIn = false,
            isActiveForGame = game != null
        )
        if (game != null) {
            profileDao.clearActiveFlagForPackage(game.packageName)
            gameDao.upsertGame(
                GameEntity.fromDomain(
                    game.copy(activeProfileId = profile.id, preferredMode = controlMode)
                )
            )
        }
        profileDao.upsertProfile(ProfileEntity.fromDomain(profile))
        overlayPreferences.setActiveOverlayContext(profile.id, game?.packageName)
        profile
    }

    suspend fun importProfiles(rawJson: String): Int = withContext(Dispatchers.IO) {
        val imported = ProfileJsonCodec.importBackupFromJson(rawJson)
        if (imported.isEmpty()) return@withContext 0
        val sanitized = imported.map {
            it.copy(
                id = UUID.randomUUID().toString(),
                isBuiltInPreset = false,
                isActiveForGame = false,
                updatedAt = System.currentTimeMillis()
            )
        }
        profileDao.upsertProfiles(sanitized.map { ProfileEntity.fromDomain(it) })
        sanitized.size
    }

    suspend fun getAllLaunchableApps(): List<InstalledAppCandidate> = withContext(Dispatchers.IO) {
        gameScanner.getAllLaunchableApps()
    }

    fun loadAppIcon(packageName: String): Bitmap? = gameScanner.loadAppIconBitmap(packageName)
}
