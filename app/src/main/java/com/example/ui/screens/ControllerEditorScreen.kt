package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ButtonColorToken
import com.example.model.ButtonShape
import com.example.model.ControlMode
import com.example.model.ControlType
import com.example.model.ControllerButtonConfig
import com.example.model.ControllerProfile
import com.example.model.GamingMode
import com.example.model.NativeKeyCatalog
import com.example.model.TouchActionBehavior
import com.example.platform.InputTelemetryEvent
import com.example.ui.components.TelemetryConsoleStrip
import com.example.ui.components.VirtualControllerCanvas
import com.example.ui.components.toComposeColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.EditorState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControllerEditorScreen(
    editorState: EditorState,
    allProfiles: List<ControllerProfile>,
    telemetryEvents: List<InputTelemetryEvent>,
    simulatedTouchTarget: Pair<Float, Float>?,
    hapticEnabled: Boolean,
    onSelectProfile: (ControllerProfile) -> Unit,
    onSetControlMode: (ControlMode) -> Unit,
    onApplyGamingMode: (GamingMode) -> Unit,
    onSelectButton: (String) -> Unit,
    onDragStart: () -> Unit,
    onMoveButtonDelta: (String, Float, Float) -> Unit,
    onMoveTouchTargetDelta: (String, Float, Float) -> Unit,
    onUpdateSelectedButton: ((ControllerButtonConfig) -> ControllerButtonConfig) -> Unit,
    onAddButton: (ControlType) -> Unit,
    onDeleteSelected: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetLayout: () -> Unit,
    onSaveProfile: () -> Unit,
    onToggleTestMode: () -> Unit,
    onUpdateGlobalOpacity: (Float) -> Unit,
    onUpdateSpacingScale: (Float) -> Unit,
    onTestButton: (ControllerButtonConfig, Boolean) -> Unit,
    onTestJoystick: (ControllerButtonConfig, Float, Float, Boolean) -> Unit,
    onClearTelemetry: () -> Unit,
    onLaunchOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = editorState.profile
    val selectedButton = profile.buttons.firstOrNull { it.id == editorState.selectedButtonId }
    var showProfileDropdown by remember { mutableStateOf(false) }
    var showAddControlSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // 1. Profile Switcher + Save Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showProfileDropdown = true }
                        .testTag("editor_profile_dropdown")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.gamingMode.displayName} • ${profile.buttons.size} controls",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Switch Profile", tint = NeonCyan)
                    }
                }

                DropdownMenu(
                    expanded = showProfileDropdown,
                    onDismissRequest = { showProfileDropdown = false },
                    modifier = Modifier.background(CarbonElevated)
                ) {
                    allProfiles.forEach { item ->
                        DropdownMenuItem(
                            text = {
                                Text("${item.name} (${item.controlMode.shortBadge})", color = TextPrimary)
                            },
                            onClick = {
                                showProfileDropdown = false
                                onSelectProfile(item)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = onSaveProfile,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (editorState.hasUnsavedChanges) NeonCyan else CarbonContainer,
                    contentColor = if (editorState.hasUnsavedChanges) ObsidianBlack else TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("editor_save_btn")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (editorState.hasUnsavedChanges) "Save*" else "Saved", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(6.dp))

        // 2. Studio Toolbar
        Surface(
            color = CarbonElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CarbonOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                FilterChip(
                    selected = editorState.isTestMode,
                    onClick = onToggleTestMode,
                    leadingIcon = {
                        Icon(
                            imageVector = if (editorState.isTestMode) Icons.Rounded.PlayCircle else Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (editorState.isTestMode) "Testing" else "Edit") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldReady.copy(alpha = 0.2f),
                        selectedLabelColor = EmeraldReady
                    ),
                    modifier = Modifier.testTag("editor_test_toggle")
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAddControlSheet = true },
                        modifier = Modifier.testTag("editor_add_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add control", tint = NeonCyan)
                    }
                    IconButton(
                        onClick = onDeleteSelected,
                        enabled = selectedButton != null && !editorState.isTestMode
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete selected",
                            tint = if (selectedButton != null) CrimsonAlert else TextSecondary.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = editorState.undoStack.isNotEmpty()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo",
                            tint = if (editorState.undoStack.isNotEmpty()) TextPrimary else TextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = editorState.redoStack.isNotEmpty()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo",
                            tint = if (editorState.redoStack.isNotEmpty()) TextPrimary else TextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(onClick = onResetLayout) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset layout", tint = AmberWarning)
                    }
                    IconButton(onClick = onLaunchOverlay) {
                        Icon(Icons.Rounded.Layers, contentDescription = "Launch Floating Overlay", tint = HyperPurple)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 3. Pinned Interactive Handheld Controller Canvas (never competes with LazyColumn vertical scroll!)
        val borderAccent = if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple
        Surface(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, borderAccent.copy(alpha = 0.55f)),
            color = ObsidianBlack,
            modifier = Modifier
                .fillMaxWidth()
                .height(255.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CarbonElevated, ObsidianBlack)
                        )
                    )
            ) {
                VirtualControllerCanvas(
                    profile = profile,
                    isEditMode = !editorState.isTestMode,
                    selectedButtonId = editorState.selectedButtonId,
                    onSelectButton = onSelectButton,
                    onDragStart = onDragStart,
                    onMoveButtonDelta = onMoveButtonDelta,
                    onMoveTouchTargetDelta = onMoveTouchTargetDelta,
                    onButtonPress = onTestButton,
                    onJoystickMove = onTestJoystick,
                    hapticEnabled = hapticEnabled,
                    simulatedTouchTarget = simulatedTouchTarget,
                    showEditorGrid = !editorState.isTestMode,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = when {
                            editorState.isTestMode -> "LIVE TEST PAD • Press buttons or drag sticks"
                            profile.controlMode == ControlMode.TOUCH_MAPPING -> "DRAG buttons & touch targets freely"
                            else -> "DRAG buttons to customize Native layout"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = borderAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 4. Scrollable Inspector, Modes & Telemetry below Canvas
        LazyColumn(
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = profile.controlMode == ControlMode.NATIVE_CONTROLLER,
                        onClick = { onSetControlMode(ControlMode.NATIVE_CONTROLLER) },
                        leadingIcon = { Icon(Icons.Rounded.Gamepad, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Native Controller") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan
                        ),
                        modifier = Modifier.weight(1f).testTag("mode_native_chip")
                    )
                    FilterChip(
                        selected = profile.controlMode == ControlMode.TOUCH_MAPPING,
                        onClick = { onSetControlMode(ControlMode.TOUCH_MAPPING) },
                        leadingIcon = { Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Touch Mapping") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HyperPurple.copy(alpha = 0.22f),
                            selectedLabelColor = HyperPurple
                        ),
                        modifier = Modifier.weight(1f).testTag("mode_touch_chip")
                    )
                }

                Spacer(Modifier.height(4.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GamingMode.entries) { gMode ->
                        FilterChip(
                            selected = profile.gamingMode == gMode,
                            onClick = { onApplyGamingMode(gMode) },
                            label = { Text(gMode.displayName, fontSize = 12.sp) }
                        )
                    }
                }
            }

            item {
                TelemetryConsoleStrip(
                    events = telemetryEvents,
                    onClear = onClearTelemetry
                )
            }

            if (selectedButton != null) {
                item {
                    Surface(
                        color = CarbonElevated,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, CarbonOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Control Inspector — ${selectedButton.type.defaultLabel}",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                            Spacer(Modifier.height(10.dp))

                            OutlinedTextField(
                                value = selectedButton.label,
                                onValueChange = { next ->
                                    onUpdateSelectedButton { it.copy(label = next.take(8)) }
                                },
                                label = { Text("Button Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(10.dp))

                            Text(
                                "Size: ${selectedButton.sizeDp.roundToInt()}dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Slider(
                                value = selectedButton.sizeDp,
                                onValueChange = { v -> onUpdateSelectedButton { it.copy(sizeDp = v) } },
                                valueRange = 36f..130f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )

                            Text(
                                "Button Opacity: ${(selectedButton.opacity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Slider(
                                value = selectedButton.opacity,
                                onValueChange = { v -> onUpdateSelectedButton { it.copy(opacity = v) } },
                                valueRange = 0.2f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = HyperPurple, activeTrackColor = HyperPurple)
                            )

                            if (!selectedButton.type.isJoystick && !selectedButton.type.isDPad) {
                                Text("Shape", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Spacer(Modifier.height(4.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(ButtonShape.entries) { shape ->
                                        FilterChip(
                                            selected = selectedButton.shape == shape,
                                            onClick = { onUpdateSelectedButton { it.copy(shape = shape) } },
                                            label = { Text(shape.label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }

                            Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ButtonColorToken.entries.forEach { token ->
                                    val c = token.toComposeColor()
                                    val selected = selectedButton.colorToken == token
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) Color.White else CarbonOutline,
                                                shape = CircleShape
                                            )
                                            .clickable { onUpdateSelectedButton { it.copy(colorToken = token) } }
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            if (selectedButton.type.isJoystick) {
                                Text(
                                    "Joystick Sensitivity: ${"%.1f".format(selectedButton.joystickSensitivity)}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Slider(
                                    value = selectedButton.joystickSensitivity,
                                    onValueChange = { v -> onUpdateSelectedButton { it.copy(joystickSensitivity = v) } },
                                    valueRange = 0.5f..2.2f
                                )
                                Text(
                                    "Deadzone: ${(selectedButton.joystickDeadzone * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Slider(
                                    value = selectedButton.joystickDeadzone,
                                    onValueChange = { v -> onUpdateSelectedButton { it.copy(joystickDeadzone = v) } },
                                    valueRange = 0.05f..0.35f
                                )
                            }

                            if (profile.controlMode == ControlMode.NATIVE_CONTROLLER) {
                                Text(
                                    "Native KeyCode Binding",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonCyan
                                )
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(NativeKeyCatalog.options) { opt ->
                                        FilterChip(
                                            selected = selectedButton.nativeKeyCode == opt.keyCode,
                                            onClick = {
                                                onUpdateSelectedButton {
                                                    it.copy(nativeKeyCode = opt.keyCode, nativeActionName = opt.actionTitle)
                                                }
                                            },
                                            label = { Text(opt.codeLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp) }
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    "Touch Target: (${(selectedButton.touchTargetXPercent * 100).roundToInt()}%, ${(selectedButton.touchTargetYPercent * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HyperPurple,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                                Spacer(Modifier.height(6.dp))
                                Text("Touch Behavior", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TouchActionBehavior.entries.forEach { behavior ->
                                        FilterChip(
                                            selected = selectedButton.touchBehavior == behavior,
                                            onClick = { onUpdateSelectedButton { it.copy(touchBehavior = behavior) } },
                                            label = { Text(behavior.label, fontSize = 11.sp) }
                                        )
                                    }
                                }
                                if (selectedButton.touchBehavior == TouchActionBehavior.REPEAT) {
                                    Text(
                                        "Repeat Interval: ${selectedButton.repeatIntervalMs} ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Slider(
                                        value = selectedButton.repeatIntervalMs.toFloat(),
                                        onValueChange = { ms -> onUpdateSelectedButton { it.copy(repeatIntervalMs = ms.toLong()) } },
                                        valueRange = 60f..500f
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Layout Appearance", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Global Controller Opacity: ${(profile.globalOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Slider(
                            value = profile.globalOpacity,
                            onValueChange = onUpdateGlobalOpacity,
                            valueRange = 0.25f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                        Text(
                            "Button Scale & Spacing: ${"%.2f".format(profile.buttonSpacingScale)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Slider(
                            value = profile.buttonSpacingScale,
                            onValueChange = onUpdateSpacingScale,
                            valueRange = 0.75f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = HyperPurple, activeTrackColor = HyperPurple)
                        )
                    }
                }
            }
        }
    }

    if (showAddControlSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddControlSheet = false },
            containerColor = CarbonElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Add Virtual Control", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(ControlType.entries) { type ->
                        Surface(
                            color = CarbonContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CarbonOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddButton(type)
                                    showAddControlSheet = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(type.name.replace('_', ' '), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                Text(type.defaultLabel, color = NeonCyan, fontFamily = JetBrainsMonoFontFamily)
                            }
                        }
                    }
                }
            }
        }
    }
}
