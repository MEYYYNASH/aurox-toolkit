package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.ToolRoutes
import com.example.ui.components.AuroxLogoMark
import com.example.ui.screens.FavoritesAndHistoryScreen
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoftwareUpdateScreen
import com.example.ui.screens.ToolsCatalogScreen
import com.example.ui.screens.UpdateAvailableDialog
import com.example.ui.theme.AuroxTheme
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.tools.ArchiveStudioScreen
import com.example.ui.tools.CalculatorSuiteScreen
import com.example.ui.tools.ColorLabScreen
import com.example.ui.tools.DevUtilitiesScreen
import com.example.ui.tools.ImageToolkitScreen
import com.example.ui.tools.JsonStudioScreen
import com.example.ui.tools.PdfToolkitScreen
import com.example.ui.tools.QrStudioScreen
import com.example.ui.tools.SecurityLabScreen
import com.example.ui.tools.TextToolkitScreen
import com.example.viewmodel.AuroxViewModel
import com.example.viewmodel.UpdateUiState
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AuroxViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            AuroxTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                AuroxRootApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavSection(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun AuroxRootApp(viewModel: AuroxViewModel) {
    val navController = rememberNavController()
    val colors = LocalAuroxColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteTools.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(850L)
        showSplash = false
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navSections = remember {
        listOf(
            NavSection(ToolRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
            NavSection(ToolRoutes.TOOLS, "Tools", Icons.Rounded.Build, Icons.Outlined.Build),
            NavSection(ToolRoutes.FILES, "Files", Icons.Rounded.Folder, Icons.Outlined.Folder),
            NavSection(ToolRoutes.FAVORITES, "Favorites", Icons.Rounded.Star, Icons.Outlined.StarBorder),
            NavSection(ToolRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }
    val topLevelRoutes = remember { navSections.map { it.route }.toSet() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ToolRoutes.HOME
    val isTopLevel = currentRoute in topLevelRoutes
    val favIds = remember(favorites) { favorites.map { it.toolId }.toSet() }

    fun navigateTo(route: String) {
        if (route in topLevelRoutes) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.bgPrimary,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(
                        containerColor = colors.bgSecondary.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navSections.forEach { sec ->
                            val selected = currentRoute == sec.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(sec.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) sec.selectedIcon else sec.unselectedIcon,
                                        contentDescription = sec.label
                                    )
                                },
                                label = { Text(sec.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.highlight,
                                    selectedTextColor = colors.highlight,
                                    indicatorColor = colors.accentPrimary.copy(alpha = 0.22f),
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary
                                ),
                                modifier = Modifier.testTag("nav_${sec.route}")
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
                if (useRail && isTopLevel) {
                    NavigationRail(
                        containerColor = colors.bgSecondary,
                        header = {
                            Spacer(Modifier.height(12.dp))
                            AuroxLogoMark(size = 38.dp)
                            Spacer(Modifier.height(12.dp))
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navSections.forEach { sec ->
                            val selected = currentRoute == sec.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(sec.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) sec.selectedIcon else sec.unselectedIcon,
                                        contentDescription = sec.label
                                    )
                                },
                                label = { Text(sec.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.highlight,
                                    selectedTextColor = colors.highlight,
                                    indicatorColor = colors.accentPrimary.copy(alpha = 0.22f),
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ToolRoutes.HOME,
                        modifier = Modifier.fillMaxSize().widthIn(max = 920.dp)
                    ) {
                        composable(ToolRoutes.HOME) {
                            HomeDashboardScreen(viewModel = viewModel, onNavigate = ::navigateTo)
                        }
                        composable(ToolRoutes.TOOLS) {
                            ToolsCatalogScreen(viewModel = viewModel, onOpenTool = ::navigateTo)
                        }
                        composable(ToolRoutes.FILES) {
                            FileManagerScreen(viewModel = viewModel)
                        }
                        composable(ToolRoutes.FAVORITES) {
                            FavoritesAndHistoryScreen(viewModel = viewModel, onNavigate = ::navigateTo)
                        }
                        composable(ToolRoutes.SETTINGS) {
                            SettingsScreen(
                                viewModel = viewModel,
                                onOpenSoftwareUpdates = { navigateTo(ToolRoutes.UPDATES) }
                            )
                        }
                        composable(ToolRoutes.SEARCH) {
                            GlobalSearchScreen(
                                viewModel = viewModel,
                                onNavigate = ::navigateTo,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.UPDATES) {
                            SoftwareUpdateScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Tool Workspaces
                        composable(ToolRoutes.TOOL_IMAGE) {
                            ImageToolkitScreen(
                                viewModel = viewModel,
                                settings = settings,
                                isFavorite = "image_toolkit" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("image_toolkit") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_PDF) {
                            PdfToolkitScreen(
                                viewModel = viewModel,
                                isFavorite = "pdf_toolkit" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("pdf_toolkit") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_QR) {
                            QrStudioScreen(
                                viewModel = viewModel,
                                isFavorite = "qr_generator" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("qr_generator") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_TEXT) {
                            TextToolkitScreen(
                                viewModel = viewModel,
                                isFavorite = "text_toolkit" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("text_toolkit") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_JSON) {
                            JsonStudioScreen(
                                viewModel = viewModel,
                                isFavorite = "json_tools" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("json_tools") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_DEV) {
                            DevUtilitiesScreen(
                                viewModel = viewModel,
                                isFavorite = "dev_utilities" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("dev_utilities") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_COLOR) {
                            ColorLabScreen(
                                viewModel = viewModel,
                                isFavorite = "color_tools" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("color_tools") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_CALCULATOR) {
                            CalculatorSuiteScreen(
                                viewModel = viewModel,
                                isFavorite = "calculator_suite" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("calculator_suite") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_SECURITY) {
                            SecurityLabScreen(
                                viewModel = viewModel,
                                isFavorite = "security_tools" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("security_tools") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ToolRoutes.TOOL_ARCHIVE) {
                            ArchiveStudioScreen(
                                viewModel = viewModel,
                                isFavorite = "archive_tools" in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool("archive_tools") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }

        // Update Available Dialog from Automatic GitHub Release Check
        val available = updateState as? UpdateUiState.Available
        if (showUpdateDialog && available != null) {
            UpdateAvailableDialog(
                release = available.release,
                installedVersion = available.installedVersion,
                onUpdateNow = {
                    viewModel.dismissUpdateDialog()
                    navigateTo(ToolRoutes.UPDATES)
                    viewModel.startApkDownload(available.release)
                },
                onLater = { viewModel.dismissUpdateDialog() },
                onSkip = { viewModel.skipUpdateVersion(available.release.versionName) }
            )
        }

        // Branded Liquid Glass Splash Overlay
        AnimatedVisibility(
            visible = showSplash && settings.animationsEnabled,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF080B14), Color(0xFF101827), Color(0xFF080B14))
                        )
                    )
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AuroxLogoMark(size = 88.dp)
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "AUROX",
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFF8FAFC)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "One App. Unlimited Possibilities.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF38BDF8)
                    )
                }
            }
        }
    }
}
