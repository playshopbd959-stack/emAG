package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ControllerEditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyGamesScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.RecentlyPlayedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseDeckTheme
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.PulseDeckViewModel
import com.example.ui.viewmodel.UiEvent

const val ROUTE_HOME = "home"
const val ROUTE_GAMES = "my_games"
const val ROUTE_CONTROLLER = "controller"
const val ROUTE_PROFILES = "game_profiles"
const val ROUTE_RECENT = "recently_played"
const val ROUTE_SETTINGS = "settings"

data class PulseDeckNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    PulseDeckNavItem(ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    PulseDeckNavItem(ROUTE_GAMES, "Games", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    PulseDeckNavItem(ROUTE_CONTROLLER, "Pad", Icons.Rounded.Gamepad, Icons.Outlined.Gamepad),
    PulseDeckNavItem(ROUTE_PROFILES, "Profiles", Icons.Rounded.Layers, Icons.Outlined.Layers),
    PulseDeckNavItem(ROUTE_RECENT, "Recent", Icons.Rounded.History, Icons.Outlined.History),
    PulseDeckNavItem(ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {

    private val viewModel: PulseDeckViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PulseDeckTheme {
                PulseDeckRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}

@Composable
fun PulseDeckRootApp(viewModel: PulseDeckViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val games by viewModel.filteredGames.collectAsStateWithLifecycle()
    val allGames by viewModel.allGames.collectAsStateWithLifecycle()
    val recentGames by viewModel.recentlyPlayedGames.collectAsStateWithLifecycle()
    val allProfiles by viewModel.allProfiles.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val filterOption by viewModel.filterOption.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val permissionSnapshot by viewModel.permissionSnapshot.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val overlaySettings by viewModel.overlaySettings.collectAsStateWithLifecycle()
    val telemetryEvents by viewModel.telemetryEvents.collectAsStateWithLifecycle()
    val simulatedTarget by viewModel.activeSimulatedTarget.collectAsStateWithLifecycle()
    val launchableApps by viewModel.launchableApps.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        tonalElevation = 4.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(0.2f))
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, fontSize = 11.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("rail_${item.route}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        enterTransition = { fadeIn(tween(180)) },
                        exitTransition = { fadeOut(tween(150)) }
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                games = allGames,
                                recentlyPlayed = recentGames,
                                activeProfile = editorState.profile,
                                overlayRunning = overlayRunning,
                                permissionSnapshot = permissionSnapshot,
                                loadIcon = viewModel::loadAppIcon,
                                onToggleOverlay = viewModel::toggleFloatingOverlay,
                                onPlayGame = { viewModel.launchGame(it) },
                                onOpenModeInEditor = { mode ->
                                    viewModel.applyGamingModeLayout(mode)
                                    navigateTopLevel(ROUTE_CONTROLLER)
                                },
                                onNavigateToGames = { navigateTopLevel(ROUTE_GAMES) },
                                onNavigateToEditor = { navigateTopLevel(ROUTE_CONTROLLER) },
                                onNavigateToSettings = { navigateTopLevel(ROUTE_SETTINGS) },
                                onRescanGames = viewModel::rescanGames
                            )
                        }

                        composable(ROUTE_GAMES) {
                            MyGamesScreen(
                                games = games,
                                searchQuery = searchQuery,
                                sortOption = sortOption,
                                filterOption = filterOption,
                                isScanning = isScanning,
                                launchableApps = launchableApps,
                                loadIcon = viewModel::loadAppIcon,
                                buildReport = viewModel::buildCompatibilityReport,
                                onSearchChange = viewModel::setSearchQuery,
                                onSortChange = viewModel::setSortOption,
                                onFilterChange = viewModel::setFilterOption,
                                onRescan = viewModel::rescanGames,
                                onLoadAppsForPicker = viewModel::loadLaunchableAppsForPicker,
                                onAddManualGame = viewModel::addManualGame,
                                onRemoveGame = viewModel::removeGame,
                                onPlayGame = { viewModel.launchGame(it) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEditControls = { game ->
                                    viewModel.openGameInEditor(game)
                                    navigateTopLevel(ROUTE_CONTROLLER)
                                },
                                onUpdateControlMode = viewModel::updateGameControlMode
                            )
                        }

                        composable(ROUTE_CONTROLLER) {
                            ControllerEditorScreen(
                                editorState = editorState,
                                allProfiles = allProfiles,
                                telemetryEvents = telemetryEvents,
                                simulatedTouchTarget = simulatedTarget,
                                hapticEnabled = overlaySettings.hapticFeedbackEnabled,
                                onSelectProfile = viewModel::loadProfileInEditor,
                                onSetControlMode = viewModel::setEditorControlMode,
                                onApplyGamingMode = viewModel::applyGamingModeLayout,
                                onSelectButton = viewModel::selectEditorButton,
                                onDragStart = viewModel::commitDragUndoSnapshot,
                                onMoveButtonDelta = viewModel::moveButtonByDelta,
                                onMoveTouchTargetDelta = viewModel::moveTouchTargetByDelta,
                                onUpdateSelectedButton = viewModel::updateSelectedButton,
                                onAddButton = viewModel::addEditorButton,
                                onDeleteSelected = viewModel::deleteSelectedButton,
                                onUndo = viewModel::undoEditor,
                                onRedo = viewModel::redoEditor,
                                onResetLayout = viewModel::resetEditorLayoutToModeDefault,
                                onSaveProfile = viewModel::saveEditorProfile,
                                onToggleTestMode = viewModel::toggleEditorTestMode,
                                onUpdateGlobalOpacity = viewModel::updateGlobalOpacity,
                                onUpdateSpacingScale = viewModel::updateButtonSpacingScale,
                                onTestButton = viewModel::handleTestCanvasButton,
                                onTestJoystick = viewModel::handleTestCanvasJoystick,
                                onClearTelemetry = viewModel::clearTelemetry,
                                onLaunchOverlay = viewModel::toggleFloatingOverlay
                            )
                        }

                        composable(ROUTE_PROFILES) {
                            ProfilesScreen(
                                profiles = allProfiles,
                                games = allGames,
                                activeProfileId = editorState.profile.id,
                                onEditProfile = { profile ->
                                    viewModel.loadProfileInEditor(profile)
                                    navigateTopLevel(ROUTE_CONTROLLER)
                                },
                                onSetActiveProfile = viewModel::setActiveProfile,
                                onCreateProfile = viewModel::createProfile,
                                onDuplicateProfile = viewModel::duplicateProfile,
                                onRenameProfile = viewModel::renameProfile,
                                onDeleteProfile = viewModel::deleteProfile,
                                buildExportProfileJson = viewModel::buildExportProfileJson,
                                buildFullBackupJson = viewModel::buildFullBackupJson,
                                onImportJson = viewModel::importProfilesFromJson
                            )
                        }

                        composable(ROUTE_RECENT) {
                            RecentlyPlayedScreen(
                                recentGames = recentGames,
                                profiles = allProfiles,
                                loadIcon = viewModel::loadAppIcon,
                                onPlayGame = { viewModel.launchGame(it) },
                                onEditControls = { game ->
                                    viewModel.openGameInEditor(game)
                                    navigateTopLevel(ROUTE_CONTROLLER)
                                },
                                onClearHistory = viewModel::clearRecentlyPlayed
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                snapshot = permissionSnapshot,
                                overlaySettings = overlaySettings,
                                games = allGames,
                                buildReport = viewModel::buildCompatibilityReport,
                                onRefreshPermissions = viewModel::refreshPermissions,
                                onDefaultOpacityChange = viewModel::setDefaultOverlayOpacity,
                                onAutoMinimizeChange = viewModel::setAutoMinimizeOnLaunch,
                                onHapticChange = viewModel::setHapticFeedback,
                                onTelemetryHudChange = viewModel::setShowTelemetryHud,
                                onRememberPillPosChange = viewModel::setRememberPillPosition,
                                onResetPillPosition = viewModel::resetPillPosition
                            )
                        }
                    }
                }
            }
        }
    }
}
