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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ControlMode
import com.example.model.GameCompatibilityReport
import com.example.model.GameEntry
import com.example.model.GameFilterOption
import com.example.model.GameSortOption
import com.example.model.InstalledAppCandidate
import com.example.ui.components.CompatibilityItemRow
import com.example.ui.components.GameAppIcon
import com.example.ui.components.GameLibraryCard
import com.example.ui.components.ModeBadge
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyGamesScreen(
    games: List<GameEntry>,
    searchQuery: String,
    sortOption: GameSortOption,
    filterOption: GameFilterOption,
    isScanning: Boolean,
    launchableApps: List<InstalledAppCandidate>,
    loadIcon: (String) -> Bitmap?,
    buildReport: (GameEntry) -> GameCompatibilityReport,
    onSearchChange: (String) -> Unit,
    onSortChange: (GameSortOption) -> Unit,
    onFilterChange: (GameFilterOption) -> Unit,
    onRescan: () -> Unit,
    onLoadAppsForPicker: () -> Unit,
    onAddManualGame: (String, Boolean?) -> Unit,
    onRemoveGame: (String) -> Unit,
    onPlayGame: (GameEntry) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onEditControls: (GameEntry) -> Unit,
    onUpdateControlMode: (GameEntry, Boolean, ControlMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var selectedGameForDetails by remember { mutableStateOf<GameEntry?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))

        // Header Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "My Games",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${games.size} installed & added titles",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onRescan,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CarbonElevated)
                        .testTag("rescan_games_btn")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            color = NeonCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Scan installed games",
                            tint = NeonCyan
                        )
                    }
                }
                Button(
                    onClick = {
                        onLoadAppsForPicker()
                        showAddSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_game_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Game", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search installed games or packages...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = CarbonOutline,
                focusedContainerColor = CarbonElevated,
                unfocusedContainerColor = CarbonElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("games_search_input")
        )

        Spacer(Modifier.height(10.dp))

        // Sort & Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GameSortOption.entries) { option ->
                FilterChip(
                    selected = sortOption == option,
                    onClick = { onSortChange(option) },
                    label = { Text(option.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan
                    )
                )
            }
            items(GameFilterOption.entries) { filter ->
                FilterChip(
                    selected = filterOption == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HyperPurple.copy(alpha = 0.22f),
                        selectedLabelColor = HyperPurple
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (games.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 24.dp)
            ) {
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_library),
                            contentDescription = "Empty game library",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No matching games found" else "No Android games detected on this device",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "PulseDeck scans apps marked as games via Android PackageManager. Add any installed app or emulator manually, or rescan after installing games.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onLoadAppsForPicker()
                                    showAddSheet = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Installed App", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onRescan,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Rescan")
                            }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(games, key = { it.packageName }) { game ->
                    GameLibraryCard(
                        game = game,
                        iconBitmap = loadIcon(game.packageName),
                        onPlayClick = { onPlayGame(game) },
                        onToggleFavorite = { onToggleFavorite(game.packageName) },
                        onEditControls = { onEditControls(game) },
                        onOpenDetails = { selectedGameForDetails = game }
                    )
                }
            }
        }
    }

    // Add Game Manually Sheet
    if (showAddSheet) {
        var manualPkgInput by remember { mutableStateOf("") }
        var appFilter by remember { mutableStateOf("") }
        var markAsNative by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = CarbonElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Add Game or App Manually",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pick any installed launchable app on your device or enter a package name.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualPkgInput,
                        onValueChange = { manualPkgInput = it },
                        placeholder = { Text("com.mojang.minecraftpe") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (manualPkgInput.isNotBlank()) {
                                onAddManualGame(manualPkgInput, markAsNative)
                                showAddSheet = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = markAsNative,
                        onClick = { markAsNative = true },
                        label = { Text("Native Controller") }
                    )
                    FilterChip(
                        selected = !markAsNative,
                        onClick = { markAsNative = false },
                        label = { Text("Touch Mapping") }
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = appFilter,
                    onValueChange = { appFilter = it },
                    placeholder = { Text("Filter installed apps (${launchableApps.size})...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                val filteredApps = launchableApps.filter {
                    appFilter.isBlank() ||
                        it.displayName.contains(appFilter, ignoreCase = true) ||
                        it.packageName.contains(appFilter, ignoreCase = true)
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        Surface(
                            color = CarbonContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CarbonOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddManualGame(app.packageName, null)
                                    showAddSheet = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                GameAppIcon(
                                    bitmap = loadIcon(app.packageName),
                                    contentDescription = app.displayName,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.Add, contentDescription = "Add", tint = NeonCyan)
                            }
                        }
                    }
                }
            }
        }
    }

    // Game Detail & Compatibility Sheet
    selectedGameForDetails?.let { game ->
        val report = remember(game) { buildReport(game) }
        ModalBottomSheet(
            onDismissRequest = { selectedGameForDetails = null },
            containerColor = CarbonElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameAppIcon(
                        bitmap = loadIcon(game.packageName),
                        contentDescription = game.displayName,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(game.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            "${game.packageName} • v${game.versionName} • SDK ${game.targetSdkVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text("Control Mode Selection", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = game.preferredMode == ControlMode.NATIVE_CONTROLLER,
                        onClick = {
                            onUpdateControlMode(game, true, ControlMode.NATIVE_CONTROLLER)
                            selectedGameForDetails = game.copy(
                                supportsNativeController = true,
                                preferredMode = ControlMode.NATIVE_CONTROLLER
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Gamepad, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Native Controller") }
                    )
                    FilterChip(
                        selected = game.preferredMode == ControlMode.TOUCH_MAPPING,
                        onClick = {
                            onUpdateControlMode(game, game.supportsNativeController, ControlMode.TOUCH_MAPPING)
                            selectedGameForDetails = game.copy(preferredMode = ControlMode.TOUCH_MAPPING)
                        },
                        leadingIcon = { Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Touch Mapping") }
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text("Compatibility Report", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                CompatibilityItemRow(report.launchCompatibility)
                Spacer(Modifier.height(6.dp))
                CompatibilityItemRow(report.overlayCompatibility)
                Spacer(Modifier.height(6.dp))
                CompatibilityItemRow(report.nativeControllerCompatibility)
                Spacer(Modifier.height(6.dp))
                CompatibilityItemRow(report.touchMappingCompatibility)

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            selectedGameForDetails = null
                            onPlayGame(game)
                        },
                        enabled = game.canLaunch,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Play Game", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            selectedGameForDetails = null
                            onEditControls(game)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Edit Layout")
                    }
                }

                if (game.isManuallyAdded) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            onRemoveGame(game.packageName)
                            selectedGameForDetails = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = CrimsonAlert),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove from Library")
                    }
                }
            }
        }
    }
}
