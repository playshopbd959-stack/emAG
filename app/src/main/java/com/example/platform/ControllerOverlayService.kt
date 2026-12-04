package com.example.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.DefaultProfileFactory
import com.example.data.PulseDeckRepository
import com.example.model.ButtonShape
import com.example.model.ControlMode
import com.example.model.ControllerButtonConfig
import com.example.model.ControllerProfile
import com.example.model.TouchActionBehavior
import com.example.ui.components.AnalogJoystickPad
import com.example.ui.components.DPadControl
import com.example.ui.components.VirtualActionButton
import com.example.ui.components.toComposeColor
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseDeckTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

class ControllerOverlayService : Service() {

    private data class OverlayWindowEntry(
        val key: String,
        val view: ComposeView,
        val params: WindowManager.LayoutParams
    )

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var repository: PulseDeckRepository

    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private val attachedWindows = mutableListOf<OverlayWindowEntry>()
    private val buttonWindows = mutableMapOf<String, OverlayWindowEntry>()
    private var passThroughRestoreJob: Job? = null

    private var isExpanded by mutableStateOf(true)
    private var isCalibrateMode by mutableStateOf(false)
    private var showQuickSettings by mutableStateOf(false)
    private var showProfileMenu by mutableStateOf(false)
    private var activeProfile by mutableStateOf<ControllerProfile?>(null)
    private var allProfiles by mutableStateOf<List<ControllerProfile>>(emptyList())
    private var overlayOpacity by mutableFloatStateOf(0.85f)
    private var hapticEnabled by mutableStateOf(true)
    private var rememberPillPos by mutableStateOf(true)
    private var savedPillX = 24
    private var savedPillY = 220

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        repository = PulseDeckRepository(applicationContext)
        createNotificationChannel()

        PulseDeckInputBridge.onBeforeTouchDispatch = { px, py, durationMs ->
            makeOverlappingButtonsTemporarilyPassThrough(px, py, durationMs)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        PulseDeckInputBridge.setOverlayRunning(true)

        val startMinimized = intent?.getBooleanExtra(EXTRA_START_MINIMIZED, false) ?: false
        val requestedProfileId = intent?.getStringExtra(EXTRA_PROFILE_ID)

        serviceScope.launch {
            val prefs = repository.overlayPreferences.settings.first()
            overlayOpacity = prefs.defaultOpacity
            hapticEnabled = prefs.hapticFeedbackEnabled
            rememberPillPos = prefs.rememberPillPosition
            savedPillX = prefs.pillX
            savedPillY = prefs.pillY
            allProfiles = repository.getAllProfilesSnapshot()
            val targetId = requestedProfileId ?: prefs.activeProfileId
            activeProfile = repository.getProfileById(targetId)
                ?: allProfiles.firstOrNull()
                ?: DefaultProfileFactory.builtInPresets().first()

            isExpanded = !startMinimized
            isCalibrateMode = false
            showQuickSettings = false
            showProfileMenu = false
            rebuildOverlayWindows()
        }

        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureLifecycleOwner(): OverlayLifecycleOwner {
        return lifecycleOwner ?: OverlayLifecycleOwner().also {
            it.onCreate()
            lifecycleOwner = it
        }
    }

    private fun createComposeWindow(
        key: String,
        params: WindowManager.LayoutParams,
        content: @Composable () -> Unit
    ): OverlayWindowEntry {
        val owner = ensureLifecycleOwner()
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                PulseDeckTheme {
                    content()
                }
            }
        }
        windowManager.addView(view, params)
        val entry = OverlayWindowEntry(key, view, params)
        attachedWindows.add(entry)
        return entry
    }

    private fun clearAllWindows() {
        passThroughRestoreJob?.cancel()
        buttonWindows.clear()
        attachedWindows.forEach { entry ->
            runCatching {
                entry.view.disposeComposition()
                windowManager.removeViewImmediate(entry.view)
            }
        }
        attachedWindows.clear()
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun rebuildOverlayWindows() {
        clearAllWindows()
        val profile = activeProfile ?: return

        if (!isExpanded) {
            val pillParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = savedPillX
                y = savedPillY
            }
            var entryRef: OverlayWindowEntry? = null
            entryRef = createComposeWindow("pill", pillParams) {
                MinimizedPill(profile, entryRef)
            }
            return
        }

        val (screenW, screenH) = PulseDeckInputBridge.screenDimensionsPx(this)
        val density = resources.displayMetrics.density

        // 1. Optional non-touchable full-screen tether lines in Calibrate + Touch Mapping mode
        if (isCalibrateMode && profile.controlMode == ControlMode.TOUCH_MAPPING) {
            val tetherParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            createComposeWindow("tether_canvas", tetherParams) {
                val p = activeProfile ?: return@createComposeWindow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    p.buttons.forEach { btn ->
                        val start = Offset(btn.xPercent * size.width, btn.yPercent * size.height)
                        val end = Offset(btn.touchTargetXPercent * size.width, btn.touchTargetYPercent * size.height)
                        drawLine(
                            color = btn.colorToken.toComposeColor().copy(alpha = 0.65f),
                            start = start,
                            end = end,
                            strokeWidth = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }
                }
            }
        }

        // 2. Individual compact WindowManager window per virtual controller button/stick/D-Pad
        profile.buttons.forEach { btn ->
            val scaledDp = (btn.sizeDp * profile.buttonSpacingScale).coerceIn(34f, 150f)
            val widthFactor = if (btn.shape == ButtonShape.PILL && !btn.type.isJoystick && !btn.type.isDPad) 1.45f else 1f
            val boxWidthPx = (scaledDp * widthFactor * density).roundToInt()
            val boxHeightPx = (scaledDp * density).roundToInt()

            val params = WindowManager.LayoutParams(
                boxWidthPx,
                boxHeightPx,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (btn.xPercent * screenW - boxWidthPx / 2f).roundToInt()
                y = (btn.yPercent * screenH - boxHeightPx / 2f).roundToInt()
            }

            var entryRef: OverlayWindowEntry? = null
            entryRef = createComposeWindow("btn_${btn.id}", params) {
                OverlaySingleControlWindow(
                    initialButton = btn,
                    boxWidthPx = boxWidthPx,
                    boxHeightPx = boxHeightPx,
                    screenW = screenW,
                    screenH = screenH,
                    entryProvider = { entryRef }
                )
            }
            buttonWindows[btn.id] = entryRef
        }

        // 3. Draggable Touch Target Crosshairs when Calibrating in Touch Mapping Mode
        if (isCalibrateMode && profile.controlMode == ControlMode.TOUCH_MAPPING) {
            val targetSizePx = (30f * density).roundToInt()
            profile.buttons.forEach { btn ->
                val params = WindowManager.LayoutParams(
                    targetSizePx,
                    targetSizePx,
                    overlayWindowType(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = (btn.touchTargetXPercent * screenW - targetSizePx / 2f).roundToInt()
                    y = (btn.touchTargetYPercent * screenH - targetSizePx / 2f).roundToInt()
                }
                var entryRef: OverlayWindowEntry? = null
                entryRef = createComposeWindow("target_${btn.id}", params) {
                    OverlayTouchTargetCrosshair(
                        btn = btn,
                        targetSizePx = targetSizePx,
                        screenW = screenW,
                        screenH = screenH,
                        entryProvider = { entryRef }
                    )
                }
            }
        }

        // 4. Compact Top Floating Control Bar (does not block any other part of screen)
        val topBarParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (10f * density).roundToInt()
        }
        createComposeWindow("topbar", topBarParams) {
            val current = activeProfile ?: return@createComposeWindow
            OverlayTopBar(current)
        }

        // 5. Optional bounded popup window for Profile Switcher or Quick Opacity Panel
        if (showProfileMenu || showQuickSettings) {
            val popupParams = WindowManager.LayoutParams(
                (280f * density).roundToInt(),
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (62f * density).roundToInt()
            }
            createComposeWindow("popup_panel", popupParams) {
                OverlayPopupPanel()
            }
        }
    }

    private fun makeOverlappingButtonsTemporarilyPassThrough(
        screenPxX: Float,
        screenPxY: Float,
        durationMs: Long
    ) {
        val overlapping = buttonWindows.values.filter { entry ->
            val left = entry.params.x.toFloat()
            val top = entry.params.y.toFloat()
            val right = left + entry.params.width
            val bottom = top + entry.params.height
            screenPxX in left..right && screenPxY in top..bottom
        }
        if (overlapping.isEmpty()) return

        serviceScope.launch {
            overlapping.forEach { entry ->
                entry.params.flags = entry.params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                runCatching { windowManager.updateViewLayout(entry.view, entry.params) }
            }
            passThroughRestoreJob?.cancel()
            passThroughRestoreJob = launch {
                delay(durationMs.coerceIn(45L, 260L))
                overlapping.forEach { entry ->
                    entry.params.flags = entry.params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                    runCatching { windowManager.updateViewLayout(entry.view, entry.params) }
                }
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun MinimizedPill(
        profile: ControllerProfile,
        entry: OverlayWindowEntry?
    ) {
        val accent = if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple
        var startRawX = 0f
        var startRawY = 0f
        var startWinX = 0
        var startWinY = 0
        var moved = false

        Surface(
            color = ObsidianBlack.copy(alpha = 0.9f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
            shadowElevation = 8.dp,
            modifier = Modifier.pointerInteropFilter { event ->
                val e = entry ?: return@pointerInteropFilter false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startRawX = event.rawX
                        startRawY = event.rawY
                        startWinX = e.params.x
                        startWinY = e.params.y
                        moved = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - startRawX
                        val dy = event.rawY - startRawY
                        if (hypot(dx, dy) > 10f) moved = true
                        e.params.x = (startWinX + dx).roundToInt()
                        e.params.y = (startWinY + dy).roundToInt()
                        savedPillX = e.params.x
                        savedPillY = e.params.y
                        runCatching { windowManager.updateViewLayout(e.view, e.params) }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (!moved) {
                            isExpanded = true
                            rebuildOverlayWindows()
                        } else if (rememberPillPos) {
                            serviceScope.launch {
                                repository.overlayPreferences.savePillPosition(savedPillX, savedPillY)
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Icon(
                    imageVector = Icons.Rounded.Gamepad,
                    contentDescription = "Expand Controller",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = profile.controlMode.shortBadge,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    @Composable
    private fun OverlayTopBar(profile: ControllerProfile) {
        val accent = if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple
        Surface(
            color = ObsidianBlack.copy(alpha = 0.86f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, CarbonOutline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            showProfileMenu = !showProfileMenu
                            showQuickSettings = false
                            rebuildOverlayWindows()
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = profile.name.take(14),
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = profile.controlMode.shortBadge,
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            val nextMode = if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) {
                                ControlMode.TOUCH_MAPPING
                            } else {
                                ControlMode.NATIVE_CONTROLLER
                            }
                            val updated = profile.copy(controlMode = nextMode)
                            activeProfile = updated
                            serviceScope.launch { repository.saveProfile(updated) }
                            rebuildOverlayWindows()
                        }
                ) {
                    Text(
                        text = if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) "NATIVE" else "TOUCH",
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = {
                        isCalibrateMode = !isCalibrateMode
                        showProfileMenu = false
                        showQuickSettings = false
                        rebuildOverlayWindows()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = "Calibrate Positions",
                        tint = if (isCalibrateMode) EmeraldReady else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = {
                        showQuickSettings = !showQuickSettings
                        showProfileMenu = false
                        rebuildOverlayWindows()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Overlay Opacity",
                        tint = if (showQuickSettings) NeonCyan else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = {
                        isExpanded = false
                        isCalibrateMode = false
                        showQuickSettings = false
                        showProfileMenu = false
                        rebuildOverlayWindows()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = { stopSelf() },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Overlay",
                        tint = CrimsonAlert,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    @Composable
    private fun OverlayPopupPanel() {
        Surface(
            color = CarbonElevated.copy(alpha = 0.96f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CarbonOutline),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (showQuickSettings) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Overlay Opacity ${(overlayOpacity * 100).roundToInt()}%",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = overlayOpacity,
                        onValueChange = { overlayOpacity = it },
                        onValueChangeFinished = {
                            serviceScope.launch { repository.overlayPreferences.setDefaultOpacity(overlayOpacity) }
                        },
                        valueRange = 0.25f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                    Text(
                        text = if (isCalibrateMode) {
                            "Drag controls & targets, then tap Layers icon to lock & play."
                        } else {
                            "Tap Layers icon to move buttons or touch targets over the game."
                        },
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            } else if (showProfileMenu) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Switch Controller Profile",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.heightIn(max = 220.dp)
                    ) {
                        items(allProfiles, key = { it.id }) { candidate ->
                            val selected = candidate.id == activeProfile?.id
                            Surface(
                                color = if (selected) NeonCyan.copy(alpha = 0.16f) else CarbonContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeProfile = candidate
                                        showProfileMenu = false
                                        serviceScope.launch {
                                            repository.overlayPreferences.setActiveOverlayContext(
                                                candidate.id,
                                                candidate.packageName
                                            )
                                        }
                                        rebuildOverlayWindows()
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = candidate.name,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = candidate.controlMode.shortBadge,
                                        color = if (candidate.controlMode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun OverlaySingleControlWindow(
        initialButton: ControllerButtonConfig,
        boxWidthPx: Int,
        boxHeightPx: Int,
        screenW: Float,
        screenH: Float,
        entryProvider: () -> OverlayWindowEntry?
    ) {
        val currentProfile = activeProfile ?: return
        val btn = currentProfile.buttons.firstOrNull { it.id == initialButton.id } ?: initialButton
        val effectiveAlpha = (btn.opacity * overlayOpacity).coerceIn(0.2f, 1.0f)

        var startRawX = 0f
        var startRawY = 0f
        var startWinX = 0
        var startWinY = 0

        val dragModifier = if (isCalibrateMode) {
            Modifier.pointerInteropFilter { event ->
                val e = entryProvider() ?: return@pointerInteropFilter false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startRawX = event.rawX
                        startRawY = event.rawY
                        startWinX = e.params.x
                        startWinY = e.params.y
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - startRawX
                        val dy = event.rawY - startRawY
                        val newX = (startWinX + dx).roundToInt().coerceIn(0, (screenW - boxWidthPx).toInt().coerceAtLeast(0))
                        val newY = (startWinY + dy).roundToInt().coerceIn(0, (screenH - boxHeightPx).toInt().coerceAtLeast(0))
                        e.params.x = newX
                        e.params.y = newY
                        runCatching { windowManager.updateViewLayout(e.view, e.params) }
                        val nx = ((newX + boxWidthPx / 2f) / screenW).coerceIn(0.04f, 0.96f)
                        val ny = ((newY + boxHeightPx / 2f) / screenH).coerceIn(0.06f, 0.94f)
                        activeProfile = currentProfile.copy(
                            buttons = currentProfile.buttons.map {
                                if (it.id == btn.id) it.copy(xPercent = nx, yPercent = ny) else it
                            }
                        )
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        activeProfile?.let { updated ->
                            serviceScope.launch { repository.saveProfile(updated) }
                        }
                        true
                    }
                    else -> false
                }
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(effectiveAlpha)
                .then(
                    if (isCalibrateMode) {
                        Modifier.border(1.5.dp, EmeraldReady.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    } else Modifier
                )
                .then(dragModifier)
        ) {
            when {
                btn.type.isJoystick -> {
                    AnalogJoystickPad(
                        config = btn,
                        isEditMode = isCalibrateMode,
                        onSelect = {},
                        onDragStartPosition = {},
                        onDragDelta = { _, _ -> },
                        onJoystickMove = { dx, dy, isReleased ->
                            handleJoystickEvent(currentProfile.controlMode, btn, dx, dy, isReleased)
                        }
                    )
                }
                btn.type.isDPad -> {
                    DPadControl(
                        config = btn,
                        isEditMode = isCalibrateMode,
                        hapticEnabled = hapticEnabled,
                        onSelect = {},
                        onDragStartPosition = {},
                        onDragDelta = { _, _ -> },
                        onDirectionPress = { dirKeyCode, dirLabel, isDown ->
                            handleControllerButtonEvent(
                                currentProfile.controlMode,
                                btn.copy(nativeKeyCode = dirKeyCode, label = dirLabel),
                                isDown
                            )
                        }
                    )
                }
                else -> {
                    VirtualActionButton(
                        config = btn,
                        isEditMode = isCalibrateMode,
                        hapticEnabled = hapticEnabled,
                        onSelect = {},
                        onDragStartPosition = {},
                        onDragDelta = { _, _ -> },
                        onPress = { isDown ->
                            handleControllerButtonEvent(currentProfile.controlMode, btn, isDown)
                        }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun OverlayTouchTargetCrosshair(
        btn: ControllerButtonConfig,
        targetSizePx: Int,
        screenW: Float,
        screenH: Float,
        entryProvider: () -> OverlayWindowEntry?
    ) {
        val accent = btn.colorToken.toComposeColor()
        var startRawX = 0f
        var startRawY = 0f
        var startWinX = 0
        var startWinY = 0

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(ObsidianBlack.copy(alpha = 0.88f))
                .border(2.dp, accent, CircleShape)
                .pointerInteropFilter { event ->
                    val e = entryProvider() ?: return@pointerInteropFilter false
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            startRawX = event.rawX
                            startRawY = event.rawY
                            startWinX = e.params.x
                            startWinY = e.params.y
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = event.rawX - startRawX
                            val dy = event.rawY - startRawY
                            val newX = (startWinX + dx).roundToInt().coerceIn(0, (screenW - targetSizePx).toInt().coerceAtLeast(0))
                            val newY = (startWinY + dy).roundToInt().coerceIn(0, (screenH - targetSizePx).toInt().coerceAtLeast(0))
                            e.params.x = newX
                            e.params.y = newY
                            runCatching { windowManager.updateViewLayout(e.view, e.params) }
                            val ntx = ((newX + targetSizePx / 2f) / screenW).coerceIn(0.02f, 0.98f)
                            val nty = ((newY + targetSizePx / 2f) / screenH).coerceIn(0.02f, 0.98f)
                            activeProfile?.let { p ->
                                activeProfile = p.copy(
                                    buttons = p.buttons.map {
                                        if (it.id == btn.id) it.copy(touchTargetXPercent = ntx, touchTargetYPercent = nty) else it
                                    }
                                )
                            }
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            activeProfile?.let { updated ->
                                serviceScope.launch { repository.saveProfile(updated) }
                            }
                            true
                        }
                        else -> false
                    }
                }
        ) {
            Text(
                text = btn.label.take(2),
                color = accent,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            )
        }
    }

    private fun handleControllerButtonEvent(
        mode: ControlMode,
        btn: ControllerButtonConfig,
        isDown: Boolean
    ) {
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
                    TouchActionBehavior.HOLD -> {
                        if (isDown) {
                            PulseDeckInputBridge.dispatchTouchHoldDown(
                                context = applicationContext,
                                pointerKey = "btn_${btn.id}",
                                normX = btn.touchTargetXPercent,
                                normY = btn.touchTargetYPercent,
                                label = btn.label
                            )
                        } else {
                            PulseDeckInputBridge.dispatchTouchHoldUp("btn_${btn.id}")
                        }
                    }
                    TouchActionBehavior.REPEAT, TouchActionBehavior.TAP -> {
                        if (isDown) {
                            PulseDeckInputBridge.dispatchTouchTap(
                                context = applicationContext,
                                normX = btn.touchTargetXPercent,
                                normY = btn.touchTargetYPercent,
                                durationMs = 45L,
                                label = btn.label
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleJoystickEvent(
        mode: ControlMode,
        btn: ControllerButtonConfig,
        dx: Float,
        dy: Float,
        isReleased: Boolean
    ) {
        if (!isReleased && abs(dx) < btn.joystickDeadzone && abs(dy) < btn.joystickDeadzone) return
        when (mode) {
            ControlMode.NATIVE_CONTROLLER -> {
                if (isReleased) return
                val keyCode = if (abs(dx) > abs(dy)) {
                    if (dx > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                } else {
                    if (dy > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
                }
                PulseDeckInputBridge.dispatchNativeTap(keyCode, btn.label)
            }
            ControlMode.TOUCH_MAPPING -> {
                PulseDeckInputBridge.dispatchTouchJoystick(
                    context = applicationContext,
                    pointerKey = "stick_${btn.id}",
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

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = Intent(this, ControllerOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openPending)
            .addAction(0, "Stop Overlay", stopPending)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        PulseDeckInputBridge.onBeforeTouchDispatch = null
        PulseDeckInputBridge.setOverlayRunning(false)
        clearAllWindows()
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "pulsedeck_overlay_channel"
        private const val NOTIFICATION_ID = 4109
        const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
        const val EXTRA_PROFILE_ID = "extra_profile_id"
        const val EXTRA_START_MINIMIZED = "extra_start_minimized"

        fun startOverlay(
            context: Context,
            profileId: String?,
            startMinimized: Boolean = false
        ) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, ControllerOverlayService::class.java).apply {
                putExtra(EXTRA_PROFILE_ID, profileId)
                putExtra(EXTRA_START_MINIMIZED, startMinimized)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopOverlay(context: Context) {
            context.stopService(Intent(context, ControllerOverlayService::class.java))
        }
    }
}
