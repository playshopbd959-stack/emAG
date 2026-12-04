package com.example.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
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
import com.example.model.ControlMode
import com.example.model.ControllerButtonConfig
import com.example.model.ControllerProfile
import com.example.ui.components.VirtualControllerCanvas
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseDeckTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ControllerOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var repository: PulseDeckRepository

    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var isExpanded by mutableStateOf(true)
    private var isCalibrateMode by mutableStateOf(false)
    private var activeProfile by mutableStateOf<ControllerProfile?>(null)
    private var allProfiles by mutableStateOf<List<ControllerProfile>>(emptyList())
    private var overlayOpacity by mutableFloatStateOf(0.85f)
    private var rememberPillPos by mutableStateOf(true)
    private var savedPillX = 24
    private var savedPillY = 220

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        repository = PulseDeckRepository(applicationContext)
        createNotificationChannel()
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

        startForeground(NOTIFICATION_ID, buildNotification())
        PulseDeckInputBridge.setOverlayRunning(true)

        val startMinimized = intent?.getBooleanExtra(EXTRA_START_MINIMIZED, false) ?: false
        val requestedProfileId = intent?.getStringExtra(EXTRA_PROFILE_ID)

        serviceScope.launch {
            val prefs = repository.overlayPreferences.settings.first()
            overlayOpacity = prefs.defaultOpacity
            rememberPillPos = prefs.rememberPillPosition
            savedPillX = prefs.pillX
            savedPillY = prefs.pillY
            allProfiles = repository.getAllProfilesSnapshot()
            val targetId = requestedProfileId ?: prefs.activeProfileId
            activeProfile = repository.getProfileById(targetId)
                ?: allProfiles.firstOrNull()
                ?: DefaultProfileFactory.builtInPresets().first()

            isExpanded = !startMinimized
            attachOrUpdateOverlayWindow()
        }

        return START_STICKY
    }

    private fun attachOrUpdateOverlayWindow() {
        if (overlayView == null) {
            val owner = OverlayLifecycleOwner().also { it.onCreate() }
            lifecycleOwner = owner

            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setContent {
                    PulseDeckTheme {
                        OverlayRootContent()
                    }
                }
            }
            overlayView = view

            val params = buildLayoutParams(expanded = isExpanded)
            layoutParams = params
            windowManager.addView(view, params)
        } else {
            layoutParams = buildLayoutParams(expanded = isExpanded)
            windowManager.updateViewLayout(overlayView, layoutParams)
        }
    }

    private fun buildLayoutParams(expanded: Boolean): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        return if (expanded) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
            }
        } else {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = savedPillX
                y = savedPillY
            }
        }
    }

    private fun toggleExpanded(expand: Boolean) {
        isExpanded = expand
        isCalibrateMode = false
        layoutParams = buildLayoutParams(expanded = expand)
        overlayView?.let { windowManager.updateViewLayout(it, layoutParams) }
    }

    @Composable
    private fun OverlayRootContent() {
        val profile = activeProfile ?: return
        if (!isExpanded) {
            MinimizedPill(profile)
        } else {
            ExpandedControllerHud(profile)
        }
    }

    @Composable
    private fun MinimizedPill(profile: ControllerProfile) {
        val accent = if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple
        Surface(
            color = ObsidianBlack.copy(alpha = 0.88f),
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val params = layoutParams ?: return@detectDragGestures
                            params.x += dragAmount.x.roundToInt()
                            params.y += dragAmount.y.roundToInt()
                            savedPillX = params.x
                            savedPillY = params.y
                            overlayView?.let { windowManager.updateViewLayout(it, params) }
                        },
                        onDragEnd = {
                            if (rememberPillPos) {
                                serviceScope.launch {
                                    repository.overlayPreferences.savePillPosition(savedPillX, savedPillY)
                                }
                            }
                        }
                    )
                }
                .clickable { toggleExpanded(true) }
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
    private fun ExpandedControllerHud(profile: ControllerProfile) {
        var showQuickSettings by remember { mutableStateOf(false) }
        var showProfileMenu by remember { mutableStateOf(false) }
        val accent = if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple

        Box(modifier = Modifier.fillMaxSize()) {
            // Top compact floating control bar
            Surface(
                color = ObsidianBlack.copy(alpha = 0.82f),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, CarbonOutline),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Profile switch dropdown
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showProfileMenu = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = profile.name,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = profile.controlMode.shortBadge,
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        DropdownMenu(
                            expanded = showProfileMenu,
                            onDismissRequest = { showProfileMenu = false },
                            modifier = Modifier.background(CarbonElevated)
                        ) {
                            allProfiles.forEach { candidate ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${candidate.name} (${candidate.controlMode.shortBadge})",
                                            color = TextPrimary,
                                            fontSize = 12.sp
                                        )
                                    },
                                    onClick = {
                                        activeProfile = candidate
                                        showProfileMenu = false
                                        serviceScope.launch {
                                            repository.overlayPreferences.setActiveOverlayContext(
                                                candidate.id,
                                                candidate.packageName
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Toggle Mode (Native vs Touch Map)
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

                    // Live Drag-Calibrate toggle
                    IconButton(
                        onClick = { isCalibrateMode = !isCalibrateMode },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Reposition Controls",
                            tint = if (isCalibrateMode) EmeraldReady else TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Opacity & Settings
                    IconButton(
                        onClick = { showQuickSettings = !showQuickSettings },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Quick Settings",
                            tint = if (showQuickSettings) NeonCyan else TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Minimize to floating pill
                    IconButton(
                        onClick = { toggleExpanded(false) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize Controller",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Close Overlay
                    IconButton(
                        onClick = { stopSelf() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Overlay",
                            tint = CrimsonAlert,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (showQuickSettings) {
                Surface(
                    color = CarbonElevated.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 60.dp)
                        .width(260.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Overlay Opacity ${(overlayOpacity * 100).roundToInt()}%",
                            color = TextPrimary,
                            fontSize = 12.sp,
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
                            text = if (isCalibrateMode) "Drag buttons now, tap Layers icon to lock & play." else "Tap Layers icon to drag buttons over game.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Virtual Controller Layout
            VirtualControllerCanvas(
                profile = profile.copy(globalOpacity = overlayOpacity),
                isEditMode = isCalibrateMode,
                selectedButtonId = null,
                onSelectButton = {},
                onMoveButton = { btnId, newX, newY ->
                    val updatedButtons = profile.buttons.map {
                        if (it.id == btnId) it.copy(xPercent = newX, yPercent = newY) else it
                    }
                    val updated = profile.copy(buttons = updatedButtons)
                    activeProfile = updated
                    serviceScope.launch { repository.saveProfile(updated) }
                },
                onMoveTouchTarget = { btnId, newTX, newTY ->
                    val updatedButtons = profile.buttons.map {
                        if (it.id == btnId) it.copy(touchTargetXPercent = newTX, touchTargetYPercent = newTY) else it
                    }
                    val updated = profile.copy(buttons = updatedButtons)
                    activeProfile = updated
                    serviceScope.launch { repository.saveProfile(updated) }
                },
                onButtonPress = { btn, isDown ->
                    handleControllerButtonEvent(profile.controlMode, btn, isDown)
                },
                onJoystickMove = { btn, dx, dy ->
                    handleJoystickEvent(profile.controlMode, btn, dx, dy)
                },
                modifier = Modifier.fillMaxSize()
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
                if (isDown) {
                    val holdMs = when (btn.touchBehavior) {
                        com.example.model.TouchActionBehavior.HOLD -> 280L
                        com.example.model.TouchActionBehavior.REPEAT -> 45L
                        com.example.model.TouchActionBehavior.TAP -> 60L
                    }
                    PulseDeckInputBridge.dispatchTouchTap(
                        context = applicationContext,
                        normX = btn.touchTargetXPercent,
                        normY = btn.touchTargetYPercent,
                        durationMs = holdMs,
                        label = btn.label
                    )
                }
            }
        }
    }

    private fun handleJoystickEvent(
        mode: ControlMode,
        btn: ControllerButtonConfig,
        dx: Float,
        dy: Float
    ) {
        if (kotlin.math.abs(dx) < btn.joystickDeadzone && kotlin.math.abs(dy) < btn.joystickDeadzone) return
        when (mode) {
            ControlMode.NATIVE_CONTROLLER -> {
                val keyCode = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                    if (dx > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                } else {
                    if (dy > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
                }
                PulseDeckInputBridge.dispatchNativeTap(keyCode, btn.label)
            }
            ControlMode.TOUCH_MAPPING -> {
                PulseDeckInputBridge.dispatchTouchJoystickSwipe(
                    context = applicationContext,
                    centerNormX = btn.touchTargetXPercent,
                    centerNormY = btn.touchTargetYPercent,
                    dx = dx,
                    dy = dy,
                    sensitivity = btn.joystickSensitivity,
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
        PulseDeckInputBridge.setOverlayRunning(false)
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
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
