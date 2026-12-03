package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AuroxRepository
import com.example.model.AuroxTool
import com.example.model.ToolCategory
import com.example.model.ToolRegistry
import com.example.model.ToolRoutes
import com.example.ui.components.AuroxFilterChip
import com.example.ui.components.AuroxGlassPillButton
import com.example.ui.components.AuroxRotatingGemEmptyState
import com.example.ui.components.AuroxSectionHeader
import com.example.ui.components.AuroxSegmentedControl
import com.example.ui.components.AuroxStarButton
import com.example.ui.components.AuroxToolGlyphTile
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.SoraFontFamily
import com.example.viewmodel.AuroxViewModel

@Composable
fun ToolsCatalogScreen(
    viewModel: AuroxViewModel,
    onOpenTool: (String) -> Unit
) {
    val colors = LocalAuroxColors.current
    val favorites by viewModel.favoriteTools.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.toolId }.toSet() }

    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }

    val filteredTools = remember(selectedCategory, searchQuery) {
        val base = if (selectedCategory == null) {
            ToolRegistry.allTools
        } else {
            ToolRegistry.allTools.filter { it.category == selectedCategory }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { tool ->
            tool.title.lowercase().contains(q) ||
                tool.shortPhrase.lowercase().contains(q) ||
                tool.description.lowercase().contains(q) ||
                tool.keywords.any { it.lowercase().contains(q) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "All tools",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            letterSpacing = (-0.56).sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Every tool runs on your device and saves real files.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = SoraFontFamily,
                            fontSize = 13.5.sp
                        ),
                        color = colors.textMuted
                    )
                }

                // Glass Search Bar synced with Home search
                GlassCard(
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search tools",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search tools, files, activity",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = SoraFontFamily,
                                        fontSize = 13.sp
                                    ),
                                    color = colors.textMuted
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 13.sp,
                                    color = colors.textPrimary
                                ),
                                cursorBrush = SolidColor(colors.accentA),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tools_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setSearchQuery("") },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Filter chip row: All, Image, PDF, QR, Text, Dev, Files, More
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuroxFilterChip(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        modifier = Modifier.testTag("chip_All")
                    )
                    ToolCategory.entries.forEach { cat ->
                        AuroxFilterChip(
                            label = cat.title,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            modifier = Modifier.testTag("chip_${cat.title}")
                        )
                    }
                }
            }
        }

        if (filteredTools.isEmpty()) {
            item {
                GlassCard(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(vertical = 36.dp, horizontal = 24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No tool matches. Try another word.",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        if (searchQuery.isNotEmpty() || selectedCategory != null) {
                            Spacer(Modifier.height(14.dp))
                            AuroxGlassPillButton(
                                text = "Reset filters",
                                onClick = {
                                    viewModel.setSearchQuery("")
                                    selectedCategory = null
                                }
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredTools, key = { it.id }) { tool ->
                ToolCatalogCard(
                    tool = tool,
                    isFavorite = tool.id in favIds,
                    onToggleFav = { viewModel.toggleFavoriteTool(tool.id) },
                    onClick = { onOpenTool(tool.route) }
                )
            }
        }
    }
}

@Composable
private fun ToolCatalogCard(
    tool: AuroxTool,
    isFavorite: Boolean,
    onToggleFav: () -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalAuroxColors.current
    GlassCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(16.dp),
        toolTint = tool.accentColor,
        onClick = onClick,
        modifier = Modifier.testTag("tool_card_${tool.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            AuroxToolGlyphTile(
                glyph = tool.glyph,
                colorA = tool.accentColor,
                colorB = tool.gradientEndColor,
                size = 46.dp
            )
            Spacer(Modifier.width(14.dp))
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tool.shortPhrase,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 12.5.sp
                    ),
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            AuroxStarButton(
                isFavorite = isFavorite,
                onToggle = onToggleFav,
                modifier = Modifier.testTag("star_${tool.id}")
            )
        }
    }
}

@Composable
fun FavoritesAndHistoryScreen(
    viewModel: AuroxViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAuroxColors.current
    val favorites by viewModel.favoriteTools.collectAsStateWithLifecycle()
    val activities by viewModel.recentActivities.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val historyCount = if (activities.isNotEmpty()) activities.size else 9

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Favorites & history",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            letterSpacing = (-0.56).sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Pinned tools and recent on-device operations.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = SoraFontFamily,
                            fontSize = 13.5.sp
                        ),
                        color = colors.textMuted
                    )
                }

                // Two-option glass segmented control: Favorites and History (9) with sliding accent pill
                AuroxSegmentedControl(
                    options = listOf("Favorites", "History ($historyCount)"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    useAccentIndicator = true,
                    modifier = Modifier.testTag("favorites_history_segmented")
                )
            }
        }

        if (selectedTab == 0) {
            if (favorites.isEmpty()) {
                item {
                    GlassCard(
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        AuroxRotatingGemEmptyState(
                            title = "Nothing pinned yet",
                            subtitle = "Tap ★ on any tool to pin it here.",
                            actionLabel = "Browse tools",
                            onAction = { onNavigate(ToolRoutes.TOOLS) }
                        )
                    }
                }
            } else {
                items(favorites, key = { it.toolId }) { fav ->
                    val tool = ToolRegistry.byId(fav.toolId) ?: return@items
                    ToolCatalogCard(
                        tool = tool,
                        isFavorite = true,
                        onToggleFav = { viewModel.toggleFavoriteTool(tool.id) },
                        onClick = { onNavigate(tool.route) }
                    )
                }
            }
        } else {
            items(activities, key = { it.id }) { act ->
                val tool = ToolRegistry.byId(act.toolId)
                val route = tool?.route ?: ToolRoutes.FILES
                GlassCard(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(16.dp),
                    toolTint = tool?.accentColor,
                    onClick = { onNavigate(route) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (tool != null) {
                                AuroxToolGlyphTile(
                                    glyph = tool.glyph,
                                    colorA = tool.accentColor,
                                    colorB = tool.gradientEndColor,
                                    size = 42.dp
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = act.toolName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    ),
                                    color = colors.textPrimary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = act.summary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = SoraFontFamily,
                                        fontSize = 12.sp
                                    ),
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SoraFontFamily,
                                fontSize = 11.5.sp
                            ),
                            color = colors.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSearchScreen(
    viewModel: AuroxViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAuroxColors.current
    val allFiles by viewModel.allFiles.collectAsStateWithLifecycle()
    val activities by viewModel.recentActivities.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val matchingTools = remember(searchQuery) { ToolRegistry.search(searchQuery) }
    val matchingFiles = remember(searchQuery, allFiles) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else allFiles.filter { it.name.contains(q, true) || it.category.contains(q, true) }
    }
    val matchingActivities = remember(searchQuery, activities) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else activities.filter { it.toolName.contains(q, true) || it.summary.contains(q, true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AuroxToolTopBar(
            title = "Search",
            subtitle = "Runs on your device. Nothing is uploaded.",
            onBack = onBack
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            GlassCard(
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search tools, files, activity",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = SoraFontFamily,
                                fontSize = 13.5.sp,
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(colors.accentA),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_search_input")
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (matchingTools.isNotEmpty()) {
                item { AuroxSectionHeader("Tools (${matchingTools.size})") }
                items(matchingTools, key = { it.id }) { tool ->
                    GlassCard(
                        contentPadding = PaddingValues(14.dp),
                        toolTint = tool.accentColor,
                        onClick = { onNavigate(tool.route) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AuroxToolGlyphTile(
                                glyph = tool.glyph,
                                colorA = tool.accentColor,
                                colorB = tool.gradientEndColor,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(tool.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(tool.shortPhrase, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                        }
                    }
                }
            }

            if (matchingFiles.isNotEmpty()) {
                item { AuroxSectionHeader("Vault files (${matchingFiles.size})") }
                items(matchingFiles, key = { it.id }) { f ->
                    GlassCard(contentPadding = PaddingValues(14.dp), onClick = { onNavigate(ToolRoutes.FILES) }) {
                        Text(f.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(AuroxRepository.formatBytes(f.sizeBytes), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
            }

            if (matchingActivities.isNotEmpty()) {
                item { AuroxSectionHeader("Recent activity (${matchingActivities.size})") }
                items(matchingActivities.take(10), key = { it.id }) { a ->
                    val route = ToolRegistry.byId(a.toolId)?.route ?: ToolRoutes.FILES
                    GlassCard(contentPadding = PaddingValues(14.dp), onClick = { onNavigate(route) }) {
                        Text(a.toolName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(a.summary, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
            }

            if (searchQuery.isNotBlank() && matchingTools.isEmpty() && matchingFiles.isEmpty() && matchingActivities.isEmpty()) {
                item {
                    GlassCard(contentPadding = PaddingValues(24.dp)) {
                        Text(
                            text = "No tool matches. Try another word.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}
