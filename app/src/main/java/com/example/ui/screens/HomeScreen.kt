package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ControlMode
import com.example.model.ControllerProfile
import com.example.model.DevicePermissionSnapshot
import com.example.model.GameEntry
import com.example.model.GamingMode
import com.example.ui.components.GameAppIcon
import com.example.ui.components.ModeBadge
import com.example.ui.components.NeonSectionHeader
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun HomeScreen(
    games: List<GameEntry>,
    recentlyPlayed: List<GameEntry>,
    activeProfile: ControllerProfile,
    overlayRunning: Boolean,
    permissionSnapshot: DevicePermissionSnapshot,
    loadIcon: (String) -> Bitmap?,
    onToggleOverlay: () -> Unit,
    onPlayGame: (GameEntry) -> Unit,
    onOpenModeInEditor: (GamingMode) -> Unit,
    onNavigateToGames: () -> Unit,
    onNavigateToEditor: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onRescanGames: () -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites = games.filter { it.isFavorite }
    val heroGame = recentlyPlayed.firstOrNull() ?: games.firstOrNull()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Handheld Console Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                color = CarbonElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_console_hero),
                        contentDescription = "Handheld console showcase",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianBlack.copy(alpha = 0.45f),
                                        ObsidianBlack.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )

                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = NeonCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (overlayRunning) EmeraldReady else NeonCyan)
                                    )
                                    Text(
                                        text = if (overlayRunning) "OVERLAY LIVE" else "PULSEDECK CONSOLE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            ModeBadge(mode = activeProfile.controlMode)
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Handheld Gaming Hub",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Active Layout: ${activeProfile.name} • ${activeProfile.buttons.size} controls",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Spacer(Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onToggleOverlay,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (overlayRunning) CrimsonAlert else NeonCyan,
                                    contentColor = if (overlayRunning) Color.White else ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_toggle_overlay_btn")
                            ) {
                                Icon(
                                    imageVector = if (overlayRunning) Icons.Rounded.Stop else Icons.Rounded.Layers,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (overlayRunning) "Stop Overlay" else "Launch Overlay",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onNavigateToEditor,
                                border = BorderStroke(1.dp, HyperPurple.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_open_editor_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = HyperPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Editor")
                            }
                        }
                    }
                }
            }
        }

        // System & Permission Readiness Strip
        item {
            Surface(
                color = CarbonElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CarbonOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToSettings() }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Controller System Readiness",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Open Settings",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReadinessChip(
                            label = "Overlay",
                            ready = permissionSnapshot.canDrawOverlays,
                            modifier = Modifier.weight(1f)
                        )
                        ReadinessChip(
                            label = "Touch Map",
                            ready = permissionSnapshot.isAccessibilityEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        ReadinessChip(
                            label = "Gamepad IME",
                            ready = permissionSnapshot.isGamepadImeSelected || permissionSnapshot.connectedPhysicalGamepads.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Continue Playing / Quick Launch Card
        item {
            NeonSectionHeader(
                title = if (recentlyPlayed.isNotEmpty()) "Continue Playing" else "Quick Launch",
                subtitle = if (heroGame != null) "Auto-loads saved controller mode" else "Scan or add games to your deck",
                actionText = "All Games",
                onAction = onNavigateToGames
            )
            Spacer(Modifier.height(10.dp))

            if (heroGame != null) {
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        GameAppIcon(
                            bitmap = loadIcon(heroGame.packageName),
                            contentDescription = heroGame.displayName,
                            modifier = Modifier.size(58.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = heroGame.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            ModeBadge(mode = heroGame.preferredMode)
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onPlayGame(heroGame) },
                            enabled = heroGame.canLaunch,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(46.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No games detected yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Scan device packages or add any installed game manually.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = onRescanGames,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Scan")
                        }
                    }
                }
            }
        }

        // Dual Control System Explainer Card (Native vs Touch Mapping)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = NeonCyan.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Gamepad, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Native Mode", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Plug-and-play KeyEvents for Minecraft, Roblox, Emulators & Racing games.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                Surface(
                    color = HyperPurple.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HyperPurple.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = HyperPurple, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Touch Map", style = MaterialTheme.typography.titleMedium, color = HyperPurple)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Custom screen coordinate mapping for Free Fire, PUBG & touchscreen titles.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Gaming Modes Carousel
        item {
            NeonSectionHeader(
                title = "Gaming Modes",
                subtitle = "Tap any handheld layout preset to customize or test",
                actionText = "Studio",
                onAction = onNavigateToEditor
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GamingMode.entries) { mode ->
                    val isNative = mode.recommendedControlMode == ControlMode.NATIVE_CONTROLLER
                    val accent = if (isNative) NeonCyan else HyperPurple
                    Surface(
                        color = CarbonElevated,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .width(172.dp)
                            .clickable { onOpenModeInEditor(mode) }
                            .testTag("home_mode_${mode.name}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                ModeBadge(mode = mode.recommendedControlMode)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = mode.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Favorites strip if user has starred games
        if (favorites.isNotEmpty()) {
            item {
                NeonSectionHeader(
                    title = "Favorites",
                    subtitle = "${favorites.size} pinned games",
                    actionText = "Library",
                    onAction = onNavigateToGames
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites, key = { it.packageName }) { game ->
                        Surface(
                            color = CarbonElevated,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CarbonOutline),
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onPlayGame(game) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                GameAppIcon(
                                    bitmap = loadIcon(game.packageName),
                                    contentDescription = game.displayName,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = game.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                ModeBadge(mode = game.preferredMode)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessChip(
    label: String,
    ready: Boolean,
    modifier: Modifier = Modifier
) {
    val color = if (ready) EmeraldReady else AmberWarning
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) TextPrimary else AmberWarning,
                maxLines = 1
            )
        }
    }
}
