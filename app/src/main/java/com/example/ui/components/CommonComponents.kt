package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CompatibilityState
import com.example.model.ControlMode
import com.example.model.FeatureCompatibilityItem
import com.example.model.GameEntry
import com.example.platform.InputTelemetryEvent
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
import com.example.ui.theme.TextTertiary

@Composable
fun ModeBadge(
    mode: ControlMode,
    modifier: Modifier = Modifier
) {
    val isNative = mode == ControlMode.NATIVE_CONTROLLER
    val color = if (isNative) NeonCyan else HyperPurple
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isNative) Icons.Rounded.Gamepad else Icons.Rounded.TouchApp,
                contentDescription = mode.displayName,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = mode.shortBadge,
                color = color,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GameAppIcon(
    bitmap: Bitmap?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(CarbonContainer, ObsidianBlack)
                )
            )
            .border(1.dp, CarbonOutline, RoundedCornerShape(14.dp))
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Gamepad,
                contentDescription = contentDescription,
                tint = NeonCyan,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun GameLibraryCard(
    game: GameEntry,
    iconBitmap: Bitmap?,
    onPlayClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditControls: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (game.preferredMode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple
    Surface(
        color = CarbonElevated,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CarbonOutline),
        modifier = modifier
            .testTag("game_card_${game.packageName}")
            .clickable { onOpenDetails() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                GameAppIcon(
                    bitmap = iconBitmap,
                    contentDescription = "${game.displayName} icon",
                    modifier = Modifier.size(52.dp)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("favorite_btn_${game.packageName}")
                ) {
                    Icon(
                        imageVector = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (game.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (game.isFavorite) CrimsonAlert else TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = game.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = game.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeBadge(mode = game.preferredMode)
                if (!game.canLaunch) {
                    Surface(
                        color = AmberWarning.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "NO LAUNCHER",
                            color = AmberWarning,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onPlayClick,
                    enabled = game.canLaunch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = ObsidianBlack,
                        disabledContainerColor = CarbonContainer,
                        disabledContentColor = TextTertiary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("play_btn_${game.packageName}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (game.canLaunch) "Play" else "Blocked",
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = CarbonContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEditControls() }
                        .testTag("edit_controls_${game.packageName}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Edit controller profile",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeonSectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = NeonCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onAction() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun CompatibilityItemRow(
    item: FeatureCompatibilityItem,
    modifier: Modifier = Modifier
) {
    val (color, label) = when (item.state) {
        CompatibilityState.SUPPORTED -> EmeraldReady to "READY"
        CompatibilityState.NEEDS_PERMISSION -> AmberWarning to "SETUP"
        CompatibilityState.LIMITED -> HyperPurple to "LIMITED"
        CompatibilityState.UNSUPPORTED -> CrimsonAlert to "UNSUPPORTED"
    }

    Surface(
        color = CarbonContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Surface(
                    color = color.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = label,
                        color = color,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            if (!item.alternativeOrAction.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.alternativeOrAction,
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }
        }
    }
}

@Composable
fun TelemetryConsoleStrip(
    events: List<InputTelemetryEvent>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBlack,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CarbonOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldReady)
                    )
                    Text(
                        text = "INPUT TELEMETRY",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                }
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onClear() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            if (events.isEmpty()) {
                Text(
                    text = "Switch to Test mode and press any button or move a joystick to verify live events.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    fontFamily = JetBrainsMonoFontFamily
                )
            } else {
                events.take(4).forEach { ev ->
                    val tagColor = if (ev.mode == ControlMode.NATIVE_CONTROLLER) NeonCyan else HyperPurple
                    Text(
                        text = "[${ev.mode.shortBadge}] ${ev.label} -> ${ev.detail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ev.dispatchedToSystem) EmeraldReady else tagColor,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
