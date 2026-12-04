package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DefaultProfileFactory
import com.example.data.OverlaySettings
import com.example.data.ProfileJsonCodec
import com.example.data.PulseDeckRepository
import com.example.model.ButtonColorToken
import com.example.model.ButtonShape
import com.example.model.ControlMode
import com.example.model.ControlType
import com.example.model.ControllerButtonConfig
import com.example.model.ControllerProfile
import com.example.model.DevicePermissionSnapshot
import com.example.model.GameCompatibilityReport
import com.example.model.GameEntry
import com.example.model.GameFilterOption
import com.example.model.GameSortOption
import com.example.model.GamingMode
import com.example.model.InstalledAppCandidate
import com.example.platform.ControllerOverlayService
import com.example.platform.InputTelemetryEvent
import com.example.platform.PermissionInspector
import com.example.platform.PulseDeckInputBridge
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
}

data class EditorState(
    val profile: ControllerProfile = DefaultProfileFactory.builtInPresets().first(),
    val selectedButtonId: String? = null,
    val isTestMode: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val undoStack: List<ControllerProfile> = emptyList(),
    val redoStack: List<ControllerProfile> = emptyList()
)

class PulseDeckViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PulseDeckRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(GameSortOption.RECENTLY_PLAYED)
    val sortOption: StateFlow<GameSortOption> = _sortOption.asStateFlow()

    private val _filterOption = MutableStateFlow(GameFilterOption.ALL)
    val filterOption: StateFlow<GameFilterOption> = _filterOption.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _permissionSnapshot = MutableStateFlow(PermissionInspector.captureSnapshot(application))
    val permissionSnapshot: StateFlow<DevicePermissionSnapshot> = _permissionSnapshot.asStateFlow()

    private val _editorState = MutableStateFlow(EditorState())
    val editorState: StateFlow<EditorState> = _editorState.asStateFlow()

    private val _launchableApps = MutableStateFlow<List<InstalledAppCandidate>>(emptyList())
    val launchableApps: StateFlow<List<InstalledAppCandidate>> = _launchableApps.asStateFlow()

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents = _uiEvents.asSharedFlow()

    val overlayRunning: StateFlow<Boolean> = PulseDeckInputBridge.overlayRunning
    val telemetryEvents: StateFlow<List<InputTelemetryEvent>> = PulseDeckInputBridge.telemetry
    val activeSimulatedTarget: StateFlow<Pair<Float, Float>?> = PulseDeckInputBridge.activeSimulatedTarget

    val overlaySettings: StateFlow<OverlaySettings> = repository.overlayPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverlaySettings())

    val allGames: StateFlow<List<GameEntry>> = repository.gamesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredGames: StateFlow<List<GameEntry>> = combine(
        allGames,
        _searchQuery,
        _sortOption,
        _filterOption
    ) { games, query, sort, filter ->
        val filtered = games.filter { g ->
            val matchesQuery = query.isBlank() ||
                g.displayName.contains(query, ignoreCase = true) ||
                g.packageName.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                GameFilterOption.ALL -> true
                GameFilterOption.NATIVE -> g.preferredMode == ControlMode.NATIVE_CONTROLLER || g.supportsNativeController
                GameFilterOption.TOUCH_MAP -> g.preferredMode == ControlMode.TOUCH_MAPPING
            }
            matchesQuery && matchesFilter
        }
        when (sort) {
            GameSortOption.RECENTLY_PLAYED -> filtered.sortedWith(
                compareByDescending<GameEntry> { it.lastPlayedAt ?: 0L }
                    .thenByDescending { it.isFavorite }
                    .thenBy { it.displayName.lowercase() }
            )
            GameSortOption.NAME -> filtered.sortedBy { it.displayName.lowercase() }
            GameSortOption.FAVORITES -> filtered.sortedWith(
                compareByDescending<GameEntry> { it.isFavorite }
                    .thenBy { it.displayName.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedGames: StateFlow<List<GameEntry>> = repository.recentlyPlayedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProfiles: StateFlow<List<ControllerProfile>> = repository.profilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _isScanning.value = true
            repository.initializeAndScanGames()
            val prefs = repository.overlayPreferences.settings.first()
            val initialProfile = repository.getProfileById(prefs.activeProfileId)
                ?: repository.getAllProfilesSnapshot().firstOrNull()
                ?: DefaultProfileFactory.builtInPresets().first()
            _editorState.value = EditorState(
                profile = initialProfile,
                selectedButtonId = initialProfile.buttons.firstOrNull()?.id
            )
            _isScanning.value = false
        }
    }

    fun refreshPermissions() {
        _permissionSnapshot.value = PermissionInspector.captureSnapshot(getApplication())
    }

    fun rescanGames() {
        viewModelScope.launch {
            _isScanning.value = true
            val count = repository.rescanDeviceGames()
            _isScanning.value = false
            _uiEvents.emit(UiEvent.ShowMessage("Scanned device library ($count games in library)"))
        }
    }

    fun loadLaunchableAppsForPicker() {
        viewModelScope.launch {
            _launchableApps.value = repository.getAllLaunchableApps()
        }
    }

    fun addManualGame(packageName: String, nativeOverride: Boolean? = null) {
        viewModelScope.launch {
            val added = repository.addManualApp(packageName, nativeOverride)
            if (added != null) {
                _uiEvents.emit(UiEvent.ShowMessage("Added ${added.displayName} (${added.preferredMode.shortBadge})"))
            } else {
                _uiEvents.emit(UiEvent.ShowMessage("Package '$packageName' not found on device"))
            }
        }
    }

    fun removeGame(packageName: String) {
        viewModelScope.launch {
            repository.removeGame(packageName)
            _uiEvents.emit(UiEvent.ShowMessage("Removed from gaming library"))
        }
    }

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch {
            repository.toggleFavorite(packageName)
        }
    }

    fun updateGameControlMode(game: GameEntry, supportsNative: Boolean, preferredMode: ControlMode) {
        viewModelScope.launch {
            repository.updateGameModePreference(game.packageName, supportsNative, preferredMode)
            val profile = repository.ensureDefaultProfileForGame(game)
            val updated = profile.copy(controlMode = preferredMode)
            repository.saveProfile(updated)
            if (_editorState.value.profile.id == updated.id) {
                _editorState.update { it.copy(profile = updated) }
            }
            _uiEvents.emit(UiEvent.ShowMessage("${game.displayName} set to ${preferredMode.displayName}"))
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: GameSortOption) {
        _sortOption.value = option
    }

    fun setFilterOption(option: GameFilterOption) {
        _filterOption.value = option
    }

    fun loadAppIcon(packageName: String): Bitmap? = repository.loadAppIcon(packageName)

    fun buildCompatibilityReport(game: GameEntry): GameCompatibilityReport {
        val snap = PermissionInspector.captureSnapshot(getApplication())
        _permissionSnapshot.value = snap
        return PermissionInspector.buildGameCompatibilityReport(game, snap)
    }

    fun launchGame(game: GameEntry, startOverlayWithGame: Boolean = true) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val intent = repository.gameScanner.getLaunchIntent(game.packageName)
            if (intent == null) {
                _uiEvents.emit(UiEvent.ShowMessage("${game.displayName} cannot be launched directly on this Android device."))
                return@launch
            }

            val profile = repository.prepareGameLaunch(game)
            _editorState.update {
                it.copy(
                    profile = profile,
                    selectedButtonId = profile.buttons.firstOrNull()?.id,
                    hasUnsavedChanges = false,
                    undoStack = emptyList(),
                    redoStack = emptyList()
                )
            }

            val snap = PermissionInspector.captureSnapshot(app)
            _permissionSnapshot.value = snap

            if (startOverlayWithGame && snap.canDrawOverlays) {
                val minimize = overlaySettings.value.autoMinimizeOnLaunch
                ControllerOverlayService.startOverlay(
                    context = app,
                    profileId = profile.id,
                    startMinimized = minimize
                )
            }

            val launched = runCatching { app.startActivity(intent) }.isSuccess
            if (launched) {
                val overlayNote = when {
                    !startOverlayWithGame -> "launched"
                    snap.canDrawOverlays -> "launched with ${profile.controlMode.displayName} overlay"
                    else -> "launched (grant Overlay permission for floating controls)"
                }
                _uiEvents.emit(UiEvent.ShowMessage("${game.displayName} $overlayNote"))
            } else {
                _uiEvents.emit(UiEvent.ShowMessage("Android blocked launching ${game.displayName}"))
            }
        }
    }

    fun toggleFloatingOverlay() {
        val app = getApplication<Application>()
        val snap = PermissionInspector.captureSnapshot(app)
        _permissionSnapshot.value = snap
        if (overlayRunning.value) {
            ControllerOverlayService.stopOverlay(app)
            viewModelScope.launch { _uiEvents.emit(UiEvent.ShowMessage("Floating controller stopped")) }
        } else {
            if (!snap.canDrawOverlays) {
                viewModelScope.launch {
                    _uiEvents.emit(UiEvent.ShowMessage("Enable 'Display over other apps' in Settings to launch the floating controller"))
                }
                PermissionInspector.openOverlayPermissionSettings(app)
            } else {
                val activeId = _editorState.value.profile.id
                ControllerOverlayService.startOverlay(app, activeId, startMinimized = false)
            }
        }
    }

    fun openGameInEditor(game: GameEntry) {
        viewModelScope.launch {
            val profile = repository.ensureDefaultProfileForGame(game)
            repository.overlayPreferences.setActiveOverlayContext(profile.id, game.packageName)
            _editorState.value = EditorState(
                profile = profile,
                selectedButtonId = profile.buttons.firstOrNull()?.id
            )
        }
    }

    fun loadProfileInEditor(profile: ControllerProfile) {
        viewModelScope.launch {
            repository.overlayPreferences.setActiveOverlayContext(profile.id, profile.packageName)
            _editorState.value = EditorState(
                profile = profile,
                selectedButtonId = profile.buttons.firstOrNull()?.id
            )
        }
    }

    // --- Controller Editor Mutators with Undo/Redo ---

    private fun pushEditorMutation(mutator: (ControllerProfile) -> ControllerProfile) {
        _editorState.update { state ->
            val nextProfile = mutator(state.profile)
            state.copy(
                profile = nextProfile,
                hasUnsavedChanges = true,
                undoStack = (state.undoStack + state.profile).takeLast(25),
                redoStack = emptyList()
            )
        }
    }

    fun selectEditorButton(buttonId: String) {
        _editorState.update { it.copy(selectedButtonId = buttonId) }
    }

    fun toggleEditorTestMode() {
        PulseDeckInputBridge.clearSimulatedTarget()
        _editorState.update { it.copy(isTestMode = !it.isTestMode) }
    }

    fun setEditorControlMode(mode: ControlMode) {
        pushEditorMutation { it.copy(controlMode = mode) }
    }

    fun applyGamingModeLayout(gamingMode: GamingMode) {
        val newButtons = DefaultProfileFactory.buttonsForMode(gamingMode)
        pushEditorMutation {
            it.copy(
                gamingMode = gamingMode,
                controlMode = gamingMode.recommendedControlMode,
                buttons = newButtons
            )
        }
        _editorState.update { it.copy(selectedButtonId = newButtons.firstOrNull()?.id) }
    }

    fun commitDragUndoSnapshot() {
        _editorState.update { state ->
            state.copy(
                undoStack = (state.undoStack + state.profile).takeLast(25),
                redoStack = emptyList()
            )
        }
    }

    fun moveButtonByDelta(buttonId: String, dxPercent: Float, dyPercent: Float) {
        _editorState.update { state ->
            val updated = state.profile.buttons.map { btn ->
                if (btn.id == buttonId) {
                    btn.copy(
                        xPercent = (btn.xPercent + dxPercent).coerceIn(0.05f, 0.95f),
                        yPercent = (btn.yPercent + dyPercent).coerceIn(0.07f, 0.93f)
                    )
                } else btn
            }
            state.copy(
                profile = state.profile.copy(buttons = updated),
                hasUnsavedChanges = true
            )
        }
    }

    fun moveTouchTargetByDelta(buttonId: String, dxPercent: Float, dyPercent: Float) {
        _editorState.update { state ->
            val updated = state.profile.buttons.map { btn ->
                if (btn.id == buttonId) {
                    btn.copy(
                        touchTargetXPercent = (btn.touchTargetXPercent + dxPercent).coerceIn(0.03f, 0.97f),
                        touchTargetYPercent = (btn.touchTargetYPercent + dyPercent).coerceIn(0.05f, 0.95f)
                    )
                } else btn
            }
            state.copy(
                profile = state.profile.copy(buttons = updated),
                hasUnsavedChanges = true
            )
        }
    }

    fun updateSelectedButton(transform: (ControllerButtonConfig) -> ControllerButtonConfig) {
        val targetId = _editorState.value.selectedButtonId ?: return
        pushEditorMutation { profile ->
            profile.copy(
                buttons = profile.buttons.map {
                    if (it.id == targetId) transform(it) else it
                }
            )
        }
    }

    fun updateGlobalOpacity(opacity: Float) {
        _editorState.update { state ->
            state.copy(
                profile = state.profile.copy(globalOpacity = opacity.coerceIn(0.25f, 1.0f)),
                hasUnsavedChanges = true
            )
        }
    }

    fun updateButtonSpacingScale(scale: Float) {
        _editorState.update { state ->
            state.copy(
                profile = state.profile.copy(buttonSpacingScale = scale.coerceIn(0.75f, 1.35f)),
                hasUnsavedChanges = true
            )
        }
    }

    fun addEditorButton(type: ControlType) {
        val newBtn = ControllerButtonConfig(
            id = "btn_${UUID.randomUUID().toString().take(8)}",
            type = type,
            label = type.defaultLabel,
            xPercent = 0.50f,
            yPercent = 0.50f,
            sizeDp = if (type.isJoystick) 96f else if (type.isDPad) 88f else 54f,
            shape = if (type == ControlType.TRIGGER_L || type == ControlType.TRIGGER_R || type == ControlType.MENU || type == ControlType.PAUSE) ButtonShape.PILL else ButtonShape.CIRCLE,
            colorToken = if (type.isJoystick || type == ControlType.TRIGGER_L || type == ControlType.BUTTON_X) ButtonColorToken.CYAN else ButtonColorToken.PURPLE,
            nativeKeyCode = when (type) {
                ControlType.BUTTON_A -> KeyEvent.KEYCODE_BUTTON_A
                ControlType.BUTTON_B -> KeyEvent.KEYCODE_BUTTON_B
                ControlType.BUTTON_X -> KeyEvent.KEYCODE_BUTTON_X
                ControlType.BUTTON_Y -> KeyEvent.KEYCODE_BUTTON_Y
                ControlType.BUTTON_Z -> KeyEvent.KEYCODE_BUTTON_Z
                ControlType.TRIGGER_L -> KeyEvent.KEYCODE_BUTTON_L1
                ControlType.TRIGGER_R -> KeyEvent.KEYCODE_BUTTON_R1
                ControlType.MENU -> KeyEvent.KEYCODE_BUTTON_START
                ControlType.PAUSE -> KeyEvent.KEYCODE_BUTTON_SELECT
                ControlType.ARROW_UP -> KeyEvent.KEYCODE_DPAD_UP
                ControlType.ARROW_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
                ControlType.ARROW_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
                ControlType.ARROW_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
                else -> KeyEvent.KEYCODE_BUTTON_C
            },
            nativeActionName = type.defaultLabel
        )
        pushEditorMutation { it.copy(buttons = it.buttons + newBtn) }
        _editorState.update { it.copy(selectedButtonId = newBtn.id) }
    }

    fun deleteSelectedButton() {
        val targetId = _editorState.value.selectedButtonId ?: return
        pushEditorMutation { profile ->
            profile.copy(buttons = profile.buttons.filterNot { it.id == targetId })
        }
        _editorState.update { state ->
            state.copy(selectedButtonId = state.profile.buttons.firstOrNull()?.id)
        }
    }

    fun undoEditor() {
        _editorState.update { state ->
            val prev = state.undoStack.lastOrNull() ?: return@update state
            state.copy(
                profile = prev,
                undoStack = state.undoStack.dropLast(1),
                redoStack = (state.redoStack + state.profile).takeLast(25),
                selectedButtonId = prev.buttons.firstOrNull()?.id,
                hasUnsavedChanges = true
            )
        }
    }

    fun redoEditor() {
        _editorState.update { state ->
            val next = state.redoStack.lastOrNull() ?: return@update state
            state.copy(
                profile = next,
                undoStack = (state.undoStack + state.profile).takeLast(25),
                redoStack = state.redoStack.dropLast(1),
                selectedButtonId = next.buttons.firstOrNull()?.id,
                hasUnsavedChanges = true
            )
        }
    }

    fun resetEditorLayoutToModeDefault() {
        val mode = _editorState.value.profile.gamingMode
        val defaults = DefaultProfileFactory.buttonsForMode(mode)
        pushEditorMutation { it.copy(buttons = defaults, globalOpacity = 0.85f, buttonSpacingScale = 1.0f) }
        _editorState.update { it.copy(selectedButtonId = defaults.firstOrNull()?.id) }
    }

    fun saveEditorProfile() {
        viewModelScope.launch {
            val current = _editorState.value.profile
            repository.saveProfile(current)
            repository.overlayPreferences.setActiveOverlayContext(current.id, current.packageName)
            _editorState.update { it.copy(hasUnsavedChanges = false) }
            _uiEvents.emit(UiEvent.ShowMessage("Saved '${current.name}'"))
        }
    }

    fun handleTestCanvasButton(btn: ControllerButtonConfig, isDown: Boolean) {
        val mode = _editorState.value.profile.controlMode
        when (mode) {
            ControlMode.NATIVE_CONTROLLER -> {
                PulseDeckInputBridge.dispatchNativeKey(
                    keyCode = btn.nativeKeyCode,
                    action = if (isDown) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP,
                    label = btn.label
                )
            }
            ControlMode.TOUCH_MAPPING -> {
                when (btn.touchBehavior) {
                    com.example.model.TouchActionBehavior.HOLD -> {
                        if (isDown) {
                            PulseDeckInputBridge.dispatchTouchHoldDown(
                                context = getApplication(),
                                pointerKey = "test_btn_${btn.id}",
                                normX = btn.touchTargetXPercent,
                                normY = btn.touchTargetYPercent,
                                label = btn.label
                            )
                        } else {
                            PulseDeckInputBridge.dispatchTouchHoldUp("test_btn_${btn.id}")
                        }
                    }
                    else -> {
                        if (isDown) {
                            PulseDeckInputBridge.dispatchTouchTap(
                                context = getApplication(),
                                normX = btn.touchTargetXPercent,
                                normY = btn.touchTargetYPercent,
                                durationMs = 55L,
                                label = btn.label
                            )
                        }
                    }
                }
            }
        }
    }

    fun handleTestCanvasJoystick(btn: ControllerButtonConfig, dx: Float, dy: Float, isReleased: Boolean) {
        if (!isReleased && kotlin.math.abs(dx) < btn.joystickDeadzone && kotlin.math.abs(dy) < btn.joystickDeadzone) return
        val mode = _editorState.value.profile.controlMode
        when (mode) {
            ControlMode.NATIVE_CONTROLLER -> {
                if (isReleased) return
                val keyCode = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                    if (dx > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                } else {
                    if (dy > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
                }
                PulseDeckInputBridge.dispatchNativeTap(keyCode, btn.label)
            }
            ControlMode.TOUCH_MAPPING -> {
                PulseDeckInputBridge.dispatchTouchJoystick(
                    context = getApplication(),
                    pointerKey = "test_stick_${btn.id}",
                    centerNormX = btn.touchTargetXPercent,
                    centerNormY = btn.touchTargetYPercent,
                    dx = dx,
                    dy = dy,
                    sensitivity = btn.joystickSensitivity,
                    isReleased = isReleased,
                    label = btn.label
                )
            }
        }
    }

    fun clearTelemetry() {
        PulseDeckInputBridge.clearTelemetry()
    }

    // --- Profile Management & JSON Backup/Restore ---

    fun createProfile(name: String, gamingMode: GamingMode, controlMode: ControlMode, game: GameEntry?) {
        viewModelScope.launch {
            val created = repository.createNewProfile(name.ifBlank { "${gamingMode.displayName} Custom" }, gamingMode, controlMode, game)
            _editorState.value = EditorState(profile = created, selectedButtonId = created.buttons.firstOrNull()?.id)
            _uiEvents.emit(UiEvent.ShowMessage("Created '${created.name}'"))
        }
    }

    fun setActiveProfile(profile: ControllerProfile) {
        viewModelScope.launch {
            repository.setActiveProfileForGame(profile)
            _editorState.value = EditorState(profile = profile, selectedButtonId = profile.buttons.firstOrNull()?.id)
            _uiEvents.emit(UiEvent.ShowMessage("Active profile: ${profile.name}"))
        }
    }

    fun duplicateProfile(profile: ControllerProfile) {
        viewModelScope.launch {
            val copy = repository.duplicateProfile(profile, "${profile.name} Copy")
            _uiEvents.emit(UiEvent.ShowMessage("Duplicated '${copy.name}'"))
        }
    }

    fun renameProfile(profileId: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameProfile(profileId, newName.trim())
            if (_editorState.value.profile.id == profileId) {
                _editorState.update { it.copy(profile = it.profile.copy(name = newName.trim())) }
            }
            _uiEvents.emit(UiEvent.ShowMessage("Renamed profile"))
        }
    }

    fun deleteProfile(profile: ControllerProfile) {
        viewModelScope.launch {
            repository.deleteProfile(profile.id)
            _uiEvents.emit(UiEvent.ShowMessage("Deleted '${profile.name}'"))
        }
    }

    fun buildExportProfileJson(profile: ControllerProfile): String =
        ProfileJsonCodec.exportProfileToJson(profile)

    suspend fun buildFullBackupJson(): String =
        ProfileJsonCodec.exportBackupToJson(repository.getAllProfilesSnapshot())

    fun importProfilesFromJson(rawJson: String) {
        viewModelScope.launch {
            val count = repository.importProfiles(rawJson)
            if (count > 0) {
                _uiEvents.emit(UiEvent.ShowMessage("Imported $count controller profile(s)"))
            } else {
                _uiEvents.emit(UiEvent.ShowMessage("Invalid or empty PulseDeck JSON file"))
            }
        }
    }

    fun clearRecentlyPlayed() {
        viewModelScope.launch {
            repository.clearPlayHistory()
            _uiEvents.emit(UiEvent.ShowMessage("Cleared play history"))
        }
    }

    // --- Overlay Preferences ---

    fun setDefaultOverlayOpacity(opacity: Float) {
        viewModelScope.launch { repository.overlayPreferences.setDefaultOpacity(opacity) }
    }

    fun setAutoMinimizeOnLaunch(enabled: Boolean) {
        viewModelScope.launch { repository.overlayPreferences.setAutoMinimizeOnLaunch(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { repository.overlayPreferences.setHapticFeedback(enabled) }
    }

    fun setShowTelemetryHud(enabled: Boolean) {
        viewModelScope.launch { repository.overlayPreferences.setShowTelemetryHud(enabled) }
    }

    fun setRememberPillPosition(enabled: Boolean) {
        viewModelScope.launch { repository.overlayPreferences.setRememberPillPosition(enabled) }
    }

    fun resetPillPosition() {
        viewModelScope.launch {
            repository.overlayPreferences.savePillPosition(24, 220)
            _uiEvents.emit(UiEvent.ShowMessage("Floating pill position reset"))
        }
    }
}
