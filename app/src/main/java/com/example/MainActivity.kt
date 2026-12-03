package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.AuroxTool
import com.example.model.ToolRegistry
import com.example.model.ToolRoutes
import com.example.ui.components.AuroxDashedDropZone
import com.example.ui.components.AuroxLogoMark
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxStarButton
import com.example.ui.components.AuroxToolGlyphTile
import com.example.ui.components.GlassCard
import com.example.ui.components.LivingGlassBackground
import com.example.ui.screens.FavoritesAndHistoryScreen
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoftwareUpdateScreen
import com.example.ui.screens.ToolsCatalogScreen
import com.example.ui.screens.UpdateAvailableDialog
import com.example.ui.theme.AuroxTheme
import com.example.ui.theme.GlassStyle
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.SoraFontFamily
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
                accentPreset = settings.accentPreset,
                glassStyle = settings.glassStyle,
                animationsEnabled = settings.animationsEnabled
            ) {
                AuroxRootApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavSection(
    val route: String,
    val label: String,
    val outlineIcon: ImageVector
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
        delay(650L)
        showSplash = false
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navSections = remember {
        listOf(
            NavSection(ToolRoutes.HOME, "Home", Icons.Outlined.Home),
            NavSection(ToolRoutes.TOOLS, "Tools", Icons.Outlined.Build),
            NavSection(ToolRoutes.FILES, "Files", Icons.Outlined.Folder),
            NavSection(ToolRoutes.FAVORITES, "Favorites", Icons.Outlined.StarBorder),
            NavSection(ToolRoutes.SETTINGS, "Settings", Icons.Outlined.Settings)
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

    fun tabIndex(route: String?): Int = navSections.indexOfFirst { it.route == route }.coerceAtLeast(0)

    LivingGlassBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isTopLevel) 84.dp else 16.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                val animDuration = if (colors.animationsEnabled) 420 else 0

                NavHost(
                    navController = navController,
                    startDestination = ToolRoutes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp),
                    enterTransition = {
                        val initialRoute = initialState.destination.route
                        val targetRoute = targetState.destination.route
                        if (targetRoute !in topLevelRoutes) {
                            // Full-screen glass sheet sliding up from the bottom (550ms)
                            slideInVertically(
                                animationSpec = tween(
                                    durationMillis = if (colors.animationsEnabled) 550 else 0,
                                    easing = FastOutSlowInEasing
                                ),
                                initialOffsetY = { it }
                            ) + fadeIn(tween(if (colors.animationsEnabled) 320 else 0))
                        } else {
                            val dir = if (tabIndex(targetRoute) >= tabIndex(initialRoute)) 1 else -1
                            slideInHorizontally(
                                animationSpec = tween(animDuration, easing = FastOutSlowInEasing),
                                initialOffsetX = { dir * 110 }
                            ) + fadeIn(tween(animDuration)) + scaleIn(
                                initialScale = 0.98f,
                                animationSpec = tween(animDuration)
                            )
                        }
                    },
                    exitTransition = {
                        val initialRoute = initialState.destination.route
                        val targetRoute = targetState.destination.route
                        if (targetRoute !in topLevelRoutes) {
                            scaleOut(targetScale = 0.97f, animationSpec = tween(animDuration)) +
                                fadeOut(tween(animDuration))
                        } else {
                            val dir = if (tabIndex(targetRoute) >= tabIndex(initialRoute)) -1 else 1
                            slideOutHorizontally(
                                animationSpec = tween(animDuration, easing = FastOutSlowInEasing),
                                targetOffsetX = { dir * 110 }
                            ) + fadeOut(tween(animDuration / 2)) + scaleOut(
                                targetScale = 0.98f,
                                animationSpec = tween(animDuration)
                            )
                        }
                    },
                    popEnterTransition = {
                        fadeIn(tween(animDuration)) + scaleIn(initialScale = 0.98f, animationSpec = tween(animDuration))
                    },
                    popExitTransition = {
                        slideOutVertically(
                            animationSpec = tween(
                                durationMillis = if (colors.animationsEnabled) 480 else 0,
                                easing = FastOutSlowInEasing
                            ),
                            targetOffsetY = { it }
                        ) + fadeOut(tween(if (colors.animationsEnabled) 300 else 0))
                    }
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

                    // 9 Tool Workspaces wrapped in the Full-Screen Glass Sheet
                    composable(ToolRoutes.TOOL_IMAGE) {
                        val tool = ToolRegistry.byId("image_toolkit")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            ImageToolkitScreen(
                                viewModel = viewModel,
                                settings = settings,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_PDF) {
                        val tool = ToolRegistry.byId("pdf_toolkit")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            PdfToolkitScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_QR) {
                        val tool = ToolRegistry.byId("qr_generator")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            QrStudioScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_TEXT) {
                        val tool = ToolRegistry.byId("text_toolkit")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            TextToolkitScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_JSON) {
                        val tool = ToolRegistry.byId("json_studio")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            JsonStudioScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_DEV) {
                        val tool = ToolRegistry.byId("dev_utilities")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            DevUtilitiesScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_ARCHIVE) {
                        val tool = ToolRegistry.byId("zip_studio")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            ArchiveStudioScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_COLOR) {
                        val tool = ToolRegistry.byId("color_converter")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            ColorLabScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_CALCULATOR) {
                        val tool = ToolRegistry.byId("unit_calculator")!!
                        AuroxToolGlassSheet(
                            tool = tool,
                            viewModel = viewModel,
                            isFavorite = tool.id in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                            onBack = { navController.popBackStack() }
                        ) {
                            CalculatorSuiteScreen(
                                viewModel = viewModel,
                                isFavorite = tool.id in favIds,
                                onToggleFavorite = { viewModel.toggleFavoriteTool(tool.id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(ToolRoutes.TOOL_SECURITY) {
                        SecurityLabScreen(
                            viewModel = viewModel,
                            isFavorite = "security_tools" in favIds,
                            onToggleFavorite = { viewModel.toggleFavoriteTool("security_tools") },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                // Floating Detached Glass Navigation Bar + Round Search Button
                if (isTopLevel) {
                    FloatingDetachedBottomBar(
                        sections = navSections,
                        currentRoute = currentRoute,
                        onSelectRoute = { route -> navigateTo(route) },
                        onSearchClick = {
                            navigateTo(ToolRoutes.HOME)
                            viewModel.requestSearchFocus()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 640.dp)
                            .navigationBarsPadding()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                    )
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
                    navigateTo(ToolRoutes.SETTINGS)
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
                    .background(Color(0xFF070A12))
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AuroxLogoMark(size = 84.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "AUROX",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            letterSpacing = (-0.7).sp
                        ),
                        color = Color(0xFFEEF2FF)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "One App. Unlimited Possibilities.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = SoraFontFamily
                        ),
                        color = colors.accentA
                    )
                }
            }
        }
    }
}

/**
 * Floating Detached Glass Pill Navigation Bar + Round Search Button:
 * - Main bar: floating glass pill (64dp high, inset 14dp from left and bottom edges),
 *   five icon-only outline tabs (Home, Tools, Files, Favorites, Settings), no text labels.
 * - Active tab: lighter glass pill (16% text colour, inner top highlight) that slides between
 *   tabs with an overshoot spring. Active icon tints to accent A, lifts 2dp and scales to 1.12.
 * - Search button: detached 64dp round glass button on the right (14dp from the right edge).
 *   Tapping it navigates to Home and focuses the search field. Scales to .88 on press.
 */
@Composable
private fun FloatingDetachedBottomBar(
    sections: List<NavSection>,
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    val selectedIndex = sections.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    val (tintStartAlpha, tintEndAlpha, rimAlpha) = when (colors.glassStyle) {
        GlassStyle.FROSTED -> Triple(0.11f, 0.04f, 0.24f)
        GlassStyle.CLEAR -> Triple(0.06f, 0.02f, 0.75f)
        GlassStyle.BLUR -> Triple(0.16f, 0.09f, 0.12f)
    }

    val glassSurfaceFill = Brush.linearGradient(
        colors = listOf(
            colors.surface.copy(alpha = if (colors.isDark) 0.78f else 0.88f),
            colors.surface2.copy(alpha = if (colors.isDark) 0.85f else 0.92f)
        )
    )
    val diagonalGlassTint = Brush.linearGradient(
        colors = listOf(
            colors.textPrimary.copy(alpha = tintStartAlpha),
            colors.textPrimary.copy(alpha = tintEndAlpha)
        )
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            colors.textPrimary.copy(alpha = rimAlpha),
            colors.textPrimary.copy(alpha = 0.13f)
        )
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Main 64dp high floating glass pill with 5 icon-only outline tabs
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(CircleShape)
                .background(glassSurfaceFill)
                .background(diagonalGlassTint)
                .drawWithContent {
                    drawContent()
                    drawLine(
                        color = colors.textPrimary.copy(alpha = rimAlpha),
                        start = Offset(28f, 1.5f),
                        end = Offset(size.width - 28f, 1.5f),
                        strokeWidth = 2f
                    )
                }
                .border(1.dp, rimBrush, CircleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val count = sections.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "navPillOffset"
            )

            // Sliding lighter glass pill (16% text colour, inner top highlight)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.16f))
                    .drawWithContent {
                        drawContent()
                        drawLine(
                            color = colors.textPrimary.copy(alpha = 0.35f),
                            start = Offset(16f, 1.5f),
                            end = Offset(size.width - 16f, 1.5f),
                            strokeWidth = 1.8f
                        )
                    }
                    .border(
                        width = 1.dp,
                        color = colors.textPrimary.copy(alpha = 0.22f),
                        shape = CircleShape
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                sections.forEachIndexed { idx, sec ->
                    val isSelected = idx == selectedIndex
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.55f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navIconScale_${sec.route}"
                    )
                    val iconLiftDp by animateDpAsState(
                        targetValue = if (isSelected) (-2).dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = 0.6f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navIconLift_${sec.route}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectRoute(sec.route) }
                            )
                            .testTag("nav_${sec.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sec.outlineIcon,
                            contentDescription = sec.label,
                            tint = if (isSelected) colors.accentA else colors.textMuted,
                            modifier = Modifier
                                .size(24.dp)
                                .offset(y = iconLiftDp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    }
                }
            }
        }

        // 2. Detached 64dp round glass search button on the right (scales to .88 on press)
        val searchInteraction = remember { MutableInteractionSource() }
        val isSearchPressed by searchInteraction.collectIsPressedAsState()
        val searchScale by animateFloatAsState(
            targetValue = if (isSearchPressed) 0.88f else 1f,
            animationSpec = spring(
                dampingRatio = 0.55f,
                stiffness = Spring.StiffnessMedium
            ),
            label = "searchBtnScale"
        )

        Box(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = searchScale
                    scaleY = searchScale
                }
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(CircleShape)
                .background(glassSurfaceFill)
                .background(diagonalGlassTint)
                .border(1.dp, rimBrush, CircleShape)
                .clickable(
                    interactionSource = searchInteraction,
                    indication = null,
                    onClick = onSearchClick
                )
                .testTag("detached_search_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = colors.textPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Full-Screen Glass Sheet wrapper for any opened Tool:
 * - 34dp top corners, 66% bg tint
 * - Top bar with Back pill and star toggle
 * - Tool icon, title, and "…Runs on your device. Nothing is uploaded."
 * - Quick glass card with dashed drop zone ("Choose files to start") and full-width inverted pill button ("Run <tool name>")
 * - Followed by the full working tool workspace
 */
@Composable
private fun AuroxToolGlassSheet(
    tool: AuroxTool,
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalAuroxColors.current
    val sheetPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importFiles(uris)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
            .background(colors.bgPrimary.copy(alpha = 0.66f))
            .border(
                width = 1.dp,
                color = colors.textPrimary.copy(alpha = 0.13f),
                shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
            )
    ) {
        // Compact glass sheet header banner with dashed drop zone and Run <tool name> pill
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(14.dp),
            toolTint = tool.accentColor
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AuroxToolGlyphTile(
                    glyph = tool.glyph,
                    colorA = tool.accentColor,
                    colorB = tool.gradientEndColor,
                    size = 42.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${tool.shortPhrase}. Runs on your device. Nothing is uploaded.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = SoraFontFamily,
                            fontSize = 11.5.sp
                        ),
                        color = colors.textMuted
                    )
                }
                AuroxStarButton(
                    isFavorite = isFavorite,
                    onToggle = onToggleFavorite
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AuroxDashedDropZone(
                        title = "Choose files to start",
                        subtitle = "Android Photo Picker & SAF · Offline",
                        accentColor = tool.accentColor,
                        onClick = { sheetPickerLauncher.launch(arrayOf("*/*")) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            AuroxPrimaryButton(
                text = "Run ${tool.title}",
                modifier = Modifier.fillMaxWidth(),
                testTagName = "sheet_run_${tool.id}",
                onClick = {
                    viewModel.logToolActivity(
                        toolId = tool.id,
                        toolName = "Ran ${tool.title}",
                        category = tool.category.id,
                        summary = "${tool.shortPhrase} · 100% on-device"
                    )
                    viewModel.showToast("${tool.title} ready on-device")
                }
            )
        }

        // Full interactive tool workspace below
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}
