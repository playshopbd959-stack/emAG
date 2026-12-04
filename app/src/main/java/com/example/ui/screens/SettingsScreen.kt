package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OverlaySettings
import com.example.model.DevicePermissionSnapshot
import com.example.model.GameCompatibilityReport
import com.example.model.GameEntry
import com.example.platform.PermissionInspector
import com.example.ui.components.CompatibilityItemRow
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    snapshot: DevicePermissionSnapshot,
    overlaySettings: OverlaySettings,
    games: List<GameEntry>,
    buildReport: (GameEntry) -> GameCompatibilityReport,
    onRefreshPermissions: () -> Unit,
    onDefaultOpacityChange: (Float) -> Unit,
    onAutoMinimizeChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onTelemetryHudChange: (Boolean) -> Unit,
    onRememberPillPosChange: (Boolean) -> Unit,
    onResetPillPosition: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inspectedGamePkg by remember(games) { mutableStateOf(games.firstOrNull()?.packageName) }
    val inspectedGame = games.firstOrNull { it.packageName == inspectedGamePkg } ?: games.firstOrNull()

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Settings & Compatibility", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        "Android ${snapshot.androidVersionRelease} (API ${snapshot.androidApiLevel}) • Real System Status",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                OutlinedButton(onClick = onRefreshPermissions, shape = RoundedCornerShape(12.dp)) {
                    Text("Refresh")
                }
            }
        }

        // Legitimate Android Permissions Section
        item {
            Text("Android Permissions & Services", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(8.dp))

            PermissionCard(
                title = "Display Over Other Apps",
                permissionKey = "SYSTEM_ALERT_WINDOW",
                granted = snapshot.canDrawOverlays,
                explanation = "Required to render the floating virtual controller overlay above running games and remember its minimized pill position.",
                actionLabel = if (snapshot.canDrawOverlays) "Manage" else "Grant Overlay",
                onAction = { PermissionInspector.openOverlayPermissionSettings(context) }
            )
            Spacer(Modifier.height(8.dp))

            PermissionCard(
                title = "Touch Mapping Accessibility Engine",
                permissionKey = "BIND_ACCESSIBILITY_SERVICE (canPerformGestures)",
                granted = snapshot.isAccessibilityEnabled,
                explanation = "Only needed for Touch Mapping Mode so virtual buttons can dispatch real screen-coordinate taps, holds, and joystick swipes. Native Controller Mode does not require Accessibility.",
                actionLabel = if (snapshot.isAccessibilityEnabled) "Configured" else "Open Accessibility",
                onAction = { PermissionInspector.openAccessibilitySettings(context) }
            )
            Spacer(Modifier.height(8.dp))

            PermissionCard(
                title = "PulseDeck Gamepad Input (IME)",
                permissionKey = "BIND_INPUT_METHOD",
                granted = snapshot.isGamepadImeSelected,
                statusOverride = when {
                    snapshot.isGamepadImeSelected -> "ACTIVE" to EmeraldReady
                    snapshot.isGamepadImeEnabled -> "ENABLED (NOT SELECTED)" to AmberWarning
                    else -> "NOT ENABLED" to AmberWarning
                },
                explanation = "Used by Native Controller Mode to send genuine Android gamepad KeyEvents (A/B/X/Y, L/R, D-Pad, Start) to compatible games like Minecraft, Roblox, and emulators without root.",
                actionLabel = if (!snapshot.isGamepadImeEnabled) "Enable IME" else "Select Input",
                onAction = {
                    if (!snapshot.isGamepadImeEnabled) {
                        PermissionInspector.openInputMethodSettings(context)
                    } else {
                        PermissionInspector.showInputMethodPicker(context)
                    }
                }
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(Modifier.height(8.dp))
                PermissionCard(
                    title = "Foreground Overlay Notification",
                    permissionKey = "POST_NOTIFICATIONS",
                    granted = snapshot.hasNotificationPermission,
                    explanation = "Displays an ongoing notification when the floating controller service is active so Android does not kill it during gameplay.",
                    actionLabel = if (snapshot.hasNotificationPermission) "Granted" else "Allow",
                    onAction = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                )
            }
        }

        // Physical Controllers Detected
        item {
            Surface(
                color = CarbonElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CarbonOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Connected Physical Gamepads", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                    Spacer(Modifier.height(4.dp))
                    if (snapshot.connectedPhysicalGamepads.isEmpty()) {
                        Text(
                            "No Bluetooth or USB hardware controller detected. Virtual overlay supports Native KeyEvents via Gamepad IME and Touch Mapping via Accessibility.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        snapshot.connectedPhysicalGamepads.forEach { name ->
                            Text("• $name", style = MaterialTheme.typography.bodyMedium, color = EmeraldReady)
                        }
                    }
                }
            }
        }

        // Per-Game Compatibility Matrix
        item {
            Text("Game Compatibility Inspector", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            if (inspectedGame == null) {
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Add or scan games in My Games to inspect per-game Launch, Overlay, Native Controller, and Touch Mapping compatibility.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(games, key = { it.packageName }) { g ->
                        FilterChip(
                            selected = g.packageName == inspectedGame.packageName,
                            onClick = { inspectedGamePkg = g.packageName },
                            label = { Text(g.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val report = remember(inspectedGame, snapshot) { buildReport(inspectedGame) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompatibilityItemRow(report.launchCompatibility)
                    CompatibilityItemRow(report.overlayCompatibility)
                    CompatibilityItemRow(report.nativeControllerCompatibility)
                    CompatibilityItemRow(report.touchMappingCompatibility)
                }
            }
        }

        // Overlay Behavior Settings
        item {
            Surface(
                color = CarbonElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CarbonOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Floating Overlay Behavior", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Default Overlay Opacity: ${(overlaySettings.defaultOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = overlaySettings.defaultOpacity,
                        onValueChange = onDefaultOpacityChange,
                        valueRange = 0.25f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )

                    SettingToggleRow(
                        title = "Minimize pill on game launch",
                        subtitle = "Starts as a small movable corner pill so it never blocks menus",
                        checked = overlaySettings.autoMinimizeOnLaunch,
                        onCheckedChange = onAutoMinimizeChange
                    )
                    SettingToggleRow(
                        title = "Haptic button feedback",
                        subtitle = "Tactile vibration when tapping virtual buttons",
                        checked = overlaySettings.hapticFeedbackEnabled,
                        onCheckedChange = onHapticChange
                    )
                    SettingToggleRow(
                        title = "Remember floating pill position",
                        subtitle = "Restores last dragged X/Y coordinates across restarts",
                        checked = overlaySettings.rememberPillPosition,
                        onCheckedChange = onRememberPillPosChange
                    )
                    SettingToggleRow(
                        title = "Show telemetry HUD in editor",
                        subtitle = "Displays dispatched KeyEvents & gesture coordinates",
                        checked = overlaySettings.showTelemetryHud,
                        onCheckedChange = onTelemetryHudChange
                    )

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onResetPillPosition,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset Floating Pill Position")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    permissionKey: String,
    granted: Boolean,
    explanation: String,
    actionLabel: String,
    onAction: () -> Unit,
    statusOverride: Pair<String, androidx.compose.ui.graphics.Color>? = null
) {
    val (statusLabel, statusColor) = statusOverride
        ?: if (granted) "GRANTED" to EmeraldReady else "REQUIRED" to AmberWarning

    Surface(
        color = CarbonElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        permissionKey,
                        style = MaterialTheme.typography.labelSmall,
                        color = HyperPurple,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(explanation, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (granted) CarbonContainer else NeonCyan,
                    contentColor = if (granted) TextPrimary else ObsidianBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("perm_btn_$permissionKey")
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
