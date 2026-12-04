package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ButtonColorToken
import com.example.model.ButtonShape
import com.example.model.ControlMode
import com.example.model.ControllerButtonConfig
import com.example.model.ControllerProfile
import com.example.model.TouchActionBehavior
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

fun ButtonColorToken.toComposeColor(): Color = when (this) {
    ButtonColorToken.CYAN -> NeonCyan
    ButtonColorToken.PURPLE -> HyperPurple
    ButtonColorToken.EMERALD -> EmeraldReady
    ButtonColorToken.AMBER -> AmberWarning
    ButtonColorToken.CRIMSON -> CrimsonAlert
    ButtonColorToken.STEALTH -> Color(0xFF94A3B8)
}

fun ButtonShape.toComposeShape(): Shape = when (this) {
    ButtonShape.CIRCLE -> CircleShape
    ButtonShape.PILL -> RoundedCornerShape(50)
    ButtonShape.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
    ButtonShape.HEXAGON -> GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) / 2f
        for (i in 0 until 6) {
            val angle = (PI / 3.0 * i) - PI / 2.0
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

@Composable
fun VirtualControllerCanvas(
    profile: ControllerProfile,
    isEditMode: Boolean,
    selectedButtonId: String?,
    onSelectButton: (String) -> Unit,
    onDragStart: () -> Unit,
    onMoveButtonDelta: (buttonId: String, dxPercent: Float, dyPercent: Float) -> Unit,
    onMoveTouchTargetDelta: (buttonId: String, dxPercent: Float, dyPercent: Float) -> Unit,
    onButtonPress: (ControllerButtonConfig, isDown: Boolean) -> Unit,
    onJoystickMove: (ControllerButtonConfig, dx: Float, dy: Float, isReleased: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hapticEnabled: Boolean = true,
    simulatedTouchTarget: Pair<Float, Float>? = null,
    showEditorGrid: Boolean = false
) {
    val density = LocalDensity.current
    val view = LocalView.current

    val currentOnSelect by rememberUpdatedState(onSelectButton)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnMoveButtonDelta by rememberUpdatedState(onMoveButtonDelta)
    val currentOnMoveTargetDelta by rememberUpdatedState(onMoveTouchTargetDelta)
    val currentOnButtonPress by rememberUpdatedState(onButtonPress)
    val currentOnJoystickMove by rememberUpdatedState(onJoystickMove)

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val currentWidthPx by rememberUpdatedState(widthPx)
        val currentHeightPx by rememberUpdatedState(heightPx)

        // Blueprint Grid, Touch Mapping Tether Lines, and Simulated Touch Target Pulse
        if (showEditorGrid || (isEditMode && profile.controlMode == ControlMode.TOUCH_MAPPING) || simulatedTouchTarget != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (showEditorGrid) {
                    val step = 36.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawLine(
                            color = CarbonOutline.copy(alpha = 0.28f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(
                            color = CarbonOutline.copy(alpha = 0.28f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                }

                if (isEditMode && profile.controlMode == ControlMode.TOUCH_MAPPING) {
                    profile.buttons.forEach { btn ->
                        val start = Offset(btn.xPercent * size.width, btn.yPercent * size.height)
                        val end = Offset(btn.touchTargetXPercent * size.width, btn.touchTargetYPercent * size.height)
                        val color = btn.colorToken.toComposeColor()
                        val isSelected = btn.id == selectedButtonId
                        drawLine(
                            color = color.copy(alpha = if (isSelected) 0.9f else 0.4f),
                            start = start,
                            end = end,
                            strokeWidth = if (isSelected) 3f else 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }
                }

                if (simulatedTouchTarget != null) {
                    val tx = simulatedTouchTarget.first * size.width
                    val ty = simulatedTouchTarget.second * size.height
                    drawCircle(
                        color = HyperPurple.copy(alpha = 0.35f),
                        radius = 24.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = NeonCyan,
                        radius = 12.dp.toPx(),
                        center = Offset(tx, ty),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // Draggable Touch Mapping Target Crosshairs
        if (isEditMode && profile.controlMode == ControlMode.TOUCH_MAPPING) {
            profile.buttons.forEach { btn ->
                val targetSizePx = with(density) { 28.dp.toPx() }
                val txPx = (btn.touchTargetXPercent * widthPx) - (targetSizePx / 2f)
                val tyPx = (btn.touchTargetYPercent * heightPx) - (targetSizePx / 2f)
                val accent = btn.colorToken.toComposeColor()
                val isSelected = btn.id == selectedButtonId

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(txPx.roundToInt(), tyPx.roundToInt()) }
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.88f))
                        .border(
                            width = if (isSelected) 2.2.dp else 1.2.dp,
                            color = accent,
                            shape = CircleShape
                        )
                        .pointerInput(btn.id) {
                            detectDragGestures(
                                onDragStart = {
                                    currentOnSelect(btn.id)
                                    currentOnDragStart()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    currentOnMoveTargetDelta(
                                        btn.id,
                                        dragAmount.x / currentWidthPx,
                                        dragAmount.y / currentHeightPx
                                    )
                                }
                            )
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
        }

        // Controller Buttons, D-Pads, and Analog Joysticks
        profile.buttons.forEach { btn ->
            val scaledDp = (btn.sizeDp * profile.buttonSpacingScale).coerceIn(34f, 150f).dp
            val widthFactor = if (btn.shape == ButtonShape.PILL && !btn.type.isJoystick && !btn.type.isDPad) 1.45f else 1f
            val boxWidthDp = scaledDp * widthFactor
            val boxHeightDp = scaledDp
            val boxWidthPx = with(density) { boxWidthDp.toPx() }
            val boxHeightPx = with(density) { boxHeightDp.toPx() }

            val leftPx = (btn.xPercent * widthPx) - (boxWidthPx / 2f)
            val topPx = (btn.yPercent * heightPx) - (boxHeightPx / 2f)
            val effectiveAlpha = (btn.opacity * profile.globalOpacity).coerceIn(0.18f, 1.0f)
            val isSelected = isEditMode && btn.id == selectedButtonId

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                    .size(width = boxWidthDp, height = boxHeightDp)
                    .alpha(effectiveAlpha)
                    .then(
                        if (isSelected) {
                            Modifier.border(2.dp, Color.White, RoundedCornerShape(16.dp))
                        } else Modifier
                    )
            ) {
                when {
                    btn.type.isJoystick -> {
                        AnalogJoystickPad(
                            config = btn,
                            isEditMode = isEditMode,
                            onSelect = { currentOnSelect(btn.id) },
                            onDragStartPosition = { currentOnDragStart() },
                            onDragDelta = { dx, dy ->
                                currentOnMoveButtonDelta(btn.id, dx / currentWidthPx, dy / currentHeightPx)
                            },
                            onJoystickMove = { jx, jy, released ->
                                currentOnJoystickMove(btn, jx, jy, released)
                            }
                        )
                    }
                    btn.type.isDPad -> {
                        DPadControl(
                            config = btn,
                            isEditMode = isEditMode,
                            hapticEnabled = hapticEnabled,
                            onSelect = { currentOnSelect(btn.id) },
                            onDragStartPosition = { currentOnDragStart() },
                            onDragDelta = { dx, dy ->
                                currentOnMoveButtonDelta(btn.id, dx / currentWidthPx, dy / currentHeightPx)
                            },
                            onDirectionPress = { dirKeyCode, dirLabel, isDown ->
                                currentOnButtonPress(btn.copy(nativeKeyCode = dirKeyCode, label = dirLabel), isDown)
                            }
                        )
                    }
                    else -> {
                        VirtualActionButton(
                            config = btn,
                            isEditMode = isEditMode,
                            hapticEnabled = hapticEnabled,
                            onSelect = { currentOnSelect(btn.id) },
                            onDragStartPosition = { currentOnDragStart() },
                            onDragDelta = { dx, dy ->
                                currentOnMoveButtonDelta(btn.id, dx / currentWidthPx, dy / currentHeightPx)
                            },
                            onPress = { isDown ->
                                if (isDown && hapticEnabled) {
                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                }
                                currentOnButtonPress(btn, isDown)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VirtualActionButton(
    config: ControllerButtonConfig,
    isEditMode: Boolean,
    hapticEnabled: Boolean,
    onSelect: () -> Unit,
    onDragStartPosition: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onPress: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "btn_scale"
    )
    val accent = config.colorToken.toComposeColor()
    val shape = config.shape.toComposeShape()

    val currentConfig by rememberUpdatedState(config)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDragStart by rememberUpdatedState(onDragStartPosition)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnPress by rememberUpdatedState(onPress)

    LaunchedEffect(isPressed, currentConfig.touchBehavior, currentConfig.repeatIntervalMs, isEditMode) {
        if (!isEditMode && isPressed && currentConfig.touchBehavior == TouchActionBehavior.REPEAT) {
            while (isPressed) {
                delay(currentConfig.repeatIntervalMs)
                currentOnPress(true)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .scale(scale)
            .clip(shape)
            .background(
                Brush.radialGradient(
                    colors = if (isPressed) {
                        listOf(accent.copy(alpha = 0.55f), CarbonContainer)
                    } else {
                        listOf(CarbonContainer.copy(alpha = 0.92f), ObsidianBlack.copy(alpha = 0.95f))
                    }
                )
            )
            .border(
                width = if (isPressed) 2.2.dp else 1.5.dp,
                color = if (isPressed) accent else accent.copy(alpha = 0.72f),
                shape = shape
            )
            .pointerInput(isEditMode, config.id) {
                if (isEditMode) {
                    detectDragGestures(
                        onDragStart = {
                            currentOnSelect()
                            currentOnDragStart()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            currentOnDragDelta(dragAmount.x, dragAmount.y)
                        }
                    )
                } else {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            currentOnPress(true)
                            tryAwaitRelease()
                            isPressed = false
                            currentOnPress(false)
                        }
                    )
                }
            }
            .then(
                if (isEditMode) {
                    Modifier.pointerInput("select_${config.id}") {
                        detectTapGestures(onTap = { currentOnSelect() })
                    }
                } else Modifier
            )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = config.label,
                color = if (isPressed) Color.White else TextPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (config.label.length > 3) 10.sp else 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center
            )
            if (isEditMode && config.nativeActionName.isNotBlank() && config.sizeDp >= 50f) {
                Text(
                    text = config.nativeActionName.take(8),
                    color = TextSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AnalogJoystickPad(
    config: ControllerButtonConfig,
    isEditMode: Boolean,
    onSelect: () -> Unit,
    onDragStartPosition: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onJoystickMove: (dx: Float, dy: Float, isReleased: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var normalizedVector by remember { mutableStateOf(Offset.Zero) }
    var isHoldingStick by remember { mutableStateOf(false) }

    val animatedX by animateFloatAsState(
        targetValue = knobOffset.x,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "jx"
    )
    val animatedY by animateFloatAsState(
        targetValue = knobOffset.y,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "jy"
    )
    val accent = config.colorToken.toComposeColor()

    val currentDeadzone by rememberUpdatedState(config.joystickDeadzone)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDragStart by rememberUpdatedState(onDragStartPosition)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnJoystickMove by rememberUpdatedState(onJoystickMove)

    // Continuous movement emission while stick is held outside deadzone
    LaunchedEffect(isHoldingStick, isEditMode) {
        if (!isEditMode && isHoldingStick) {
            while (isHoldingStick) {
                val vec = normalizedVector
                if (abs(vec.x) >= currentDeadzone || abs(vec.y) >= currentDeadzone) {
                    currentOnJoystickMove(vec.x, vec.y, false)
                }
                delay(90L)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isEditMode, config.id) {
                if (isEditMode) {
                    detectDragGestures(
                        onDragStart = {
                            currentOnSelect()
                            currentOnDragStart()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            currentOnDragDelta(dragAmount.x, dragAmount.y)
                        }
                    )
                } else {
                    val maxRadius = (size.width / 2f) * 0.62f
                    detectDragGestures(
                        onDragStart = { offset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val delta = offset - center
                            val dist = hypot(delta.x, delta.y).coerceAtLeast(1f)
                            val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                            knobOffset = clamped
                            val norm = Offset(clamped.x / maxRadius, clamped.y / maxRadius)
                            normalizedVector = norm
                            isHoldingStick = true
                            currentOnJoystickMove(norm.x, norm.y, false)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val delta = change.position - center
                            val dist = hypot(delta.x, delta.y).coerceAtLeast(1f)
                            val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                            knobOffset = clamped
                            val norm = Offset(clamped.x / maxRadius, clamped.y / maxRadius)
                            normalizedVector = norm
                            currentOnJoystickMove(norm.x, norm.y, false)
                        },
                        onDragEnd = {
                            isHoldingStick = false
                            knobOffset = Offset.Zero
                            normalizedVector = Offset.Zero
                            currentOnJoystickMove(0f, 0f, true)
                        },
                        onDragCancel = {
                            isHoldingStick = false
                            knobOffset = Offset.Zero
                            normalizedVector = Offset.Zero
                            currentOnJoystickMove(0f, 0f, true)
                        }
                    )
                }
            }
            .then(
                if (isEditMode) {
                    Modifier.pointerInput("select_joy_${config.id}") {
                        detectTapGestures(onTap = { currentOnSelect() })
                    }
                } else Modifier
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = ObsidianBlack.copy(alpha = 0.72f),
                radius = radius,
                center = center
            )
            drawCircle(
                color = accent.copy(alpha = 0.55f),
                radius = radius - 2.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = accent.copy(alpha = 0.22f),
                radius = radius * config.joystickDeadzone,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            val thumbCenter = center + Offset(animatedX, animatedY)
            val thumbRadius = radius * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.65f), CarbonContainer),
                    center = thumbCenter,
                    radius = thumbRadius
                ),
                radius = thumbRadius,
                center = thumbCenter
            )
            drawCircle(
                color = accent,
                radius = thumbRadius,
                center = thumbCenter,
                style = Stroke(width = 2.dp.toPx())
            )
        }
        Text(
            text = config.label,
            color = TextSecondary,
            fontSize = 9.sp,
            fontFamily = JetBrainsMonoFontFamily,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )
    }
}

@Composable
fun DPadControl(
    config: ControllerButtonConfig,
    isEditMode: Boolean,
    hapticEnabled: Boolean,
    onSelect: () -> Unit,
    onDragStartPosition: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDirectionPress: (keyCode: Int, label: String, isDown: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val accent = config.colorToken.toComposeColor()
    var activeDir by remember { mutableStateOf<String?>(null) }

    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDragStart by rememberUpdatedState(onDragStartPosition)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDirectionPress by rememberUpdatedState(onDirectionPress)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianBlack.copy(alpha = 0.75f))
            .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .pointerInput(isEditMode, config.id) {
                if (isEditMode) {
                    detectDragGestures(
                        onDragStart = {
                            currentOnSelect()
                            currentOnDragStart()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            currentOnDragDelta(dragAmount.x, dragAmount.y)
                        }
                    )
                } else {
                    detectTapGestures(
                        onPress = { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val angle = atan2(offset.y - cy, offset.x - cx) * 180.0 / PI
                            val (keyCode, label) = when {
                                angle in -135.0..-45.0 -> android.view.KeyEvent.KEYCODE_DPAD_UP to "D-UP"
                                angle in 45.0..135.0 -> android.view.KeyEvent.KEYCODE_DPAD_DOWN to "D-DOWN"
                                angle > -45.0 && angle < 45.0 -> android.view.KeyEvent.KEYCODE_DPAD_RIGHT to "D-RIGHT"
                                else -> android.view.KeyEvent.KEYCODE_DPAD_LEFT to "D-LEFT"
                            }
                            activeDir = label
                            if (hapticEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            }
                            currentOnDirectionPress(keyCode, label, true)
                            tryAwaitRelease()
                            activeDir = null
                            currentOnDirectionPress(keyCode, label, false)
                        }
                    )
                }
            }
            .then(
                if (isEditMode) {
                    Modifier.pointerInput("select_dpad_${config.id}") {
                        detectTapGestures(onTap = { currentOnSelect() })
                    }
                } else Modifier
            )
    ) {
        Text(
            text = "▲",
            color = if (activeDir == "D-UP") accent else TextPrimary,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
        )
        Text(
            text = "▼",
            color = if (activeDir == "D-DOWN") accent else TextPrimary,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
        )
        Text(
            text = "◀",
            color = if (activeDir == "D-LEFT") accent else TextPrimary,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
        )
        Text(
            text = "▶",
            color = if (activeDir == "D-RIGHT") accent else TextPrimary,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
        )
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(CarbonContainer)
                .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
        )
    }
}
