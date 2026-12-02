package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AuroxRepository
import com.example.model.AuroxTool
import com.example.model.ToolCategory
import com.example.model.ToolRegistry
import com.example.model.ToolRoutes
import com.example.ui.components.AuroxConfirmDialog
import com.example.ui.components.AuroxEmptyState
import com.example.ui.components.AuroxIconBadge
import com.example.ui.components.AuroxSectionHeader
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.viewmodel.AuroxViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolsCatalogScreen(
    viewModel: AuroxViewModel,
    onOpenTool: (String) -> Unit
) {
    val colors = LocalAuroxColors.current
    val favorites by viewModel.favoriteTools.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.toolId }.toSet() }

    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }
    var moreExpanded by remember { mutableStateOf(true) }

    val coreTools = remember(selectedCategory) {
        if (selectedCategory == null) ToolRegistry.allTools.filter { it.category != ToolCategory.MORE }
        else ToolRegistry.allTools.filter { it.category == selectedCategory }
    }
    val moreTools = remember { ToolRegistry.allTools.filter { it.category == ToolCategory.MORE } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.bgPrimary),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("All Tools", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Text("Every utility executes locally with real file outputs.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                    ToolCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.title) }
                        )
                    }
                }
            }
        }

        items(coreTools, key = { it.id }) { tool ->
            ToolCatalogCard(
                tool = tool,
                isFavorite = tool.id in favIds,
                onToggleFav = { viewModel.toggleFavoriteTool(tool.id) },
                onClick = { onOpenTool(tool.route) }
            )
        }

        // Expandable MORE TOOLS section when viewing All
        if (selectedCategory == null) {
            item {
                GlassCard(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = { moreExpanded = !moreExpanded }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("MORE TOOLS", style = MaterialTheme.typography.titleSmall, color = colors.highlight)
                            Text("Color Lab, Scientific Calculator, Security & ZIP Archives", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Icon(
                            if (moreExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle More Tools",
                            tint = colors.highlight
                        )
                    }
                }
            }
            if (moreExpanded) {
                items(moreTools, key = { it.id }) { tool ->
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
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
        modifier = Modifier.testTag("tool_card_${tool.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            AuroxIconBadge(tool.icon, tool.accentColor, tool.title, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tool.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(tool.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onToggleFav) {
                Icon(
                    if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite tool",
                    tint = if (isFavorite) Color(0xFFF59E0B) else colors.textSecondary
                )
            }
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
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgPrimary)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("Favorites & History", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text("Pin & reorder your favorite tools or review recent file operations.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = colors.bgSecondary, contentColor = colors.accentSecondary) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Favorites (${favorites.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("History (${activities.size})") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (favorites.isEmpty()) {
                    item {
                        AuroxEmptyState(
                            title = "No Favorite Tools Pinned",
                            message = "Tap the star icon on any tool to pin it here and on your Home dashboard for instant one-tap access.",
                            illustrationRes = R.drawable.img_empty_spark_1796211630314,
                            actionLabel = "Browse Tools",
                            onAction = { onNavigate(ToolRoutes.TOOLS) }
                        )
                    }
                } else {
                    itemsIndexed(favorites, key = { _, item -> item.toolId }) { idx, fav ->
                        val tool = ToolRegistry.byId(fav.toolId) ?: return@itemsIndexed
                        GlassCard(contentPadding = PaddingValues(12.dp), onClick = { onNavigate(tool.route) }) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                AuroxIconBadge(tool.icon, tool.accentColor, tool.title, size = 42.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tool.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(tool.category.title, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = { viewModel.reorderFavoriteTool(idx, idx - 1) }
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up") }
                                IconButton(
                                    enabled = idx < favorites.lastIndex,
                                    onClick = { viewModel.reorderFavoriteTool(idx, idx + 1) }
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down") }
                                IconButton(onClick = { viewModel.toggleFavoriteTool(tool.id) }) {
                                    Icon(Icons.Rounded.Star, contentDescription = "Unpin", tint = Color(0xFFF59E0B))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val fmt = remember { SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()) }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    GlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Record Local History", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("Disable to stop logging recent tools & operations.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Switch(
                                checked = settings.historyRecordingEnabled,
                                onCheckedChange = { viewModel.setHistoryRecordingEnabled(it) }
                            )
                        }
                        if (activities.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { showClearConfirm = true }) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Clear All History")
                            }
                        }
                    }
                }

                if (activities.isEmpty()) {
                    item {
                        AuroxEmptyState(
                            title = "History is Clean",
                            message = "Your recent tool runs and local file exports will appear here chronologically.",
                            illustrationRes = R.drawable.img_empty_spark_1796211630314
                        )
                    }
                } else {
                    items(activities, key = { it.id }) { act ->
                        val route = ToolRegistry.byId(act.toolId)?.route ?: ToolRoutes.FILES
                        GlassCard(contentPadding = PaddingValues(12.dp), onClick = { onNavigate(route) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(act.toolName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(act.summary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                Text(fmt.format(Date(act.timestamp)), style = MaterialTheme.typography.labelSmall, color = colors.highlight)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AuroxConfirmDialog(
            title = "Clear History?",
            message = "This removes all recent activity entries and resets local dashboard counters.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = {
                viewModel.clearHistory()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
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
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    val matchingTools = remember(query) { ToolRegistry.search(query) }
    val matchingFiles = remember(query, allFiles) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else allFiles.filter { it.name.contains(q, true) || it.category.contains(q, true) }
    }
    val matchingActivities = remember(query, activities) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else activities.filter { it.toolName.contains(q, true) || it.summary.contains(q, true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgPrimary)) {
        AuroxToolTopBar(title = "Global Search", subtitle = "Tools, Categories, Vault Files & Activities", onBack = onBack)

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Try 'PDF', 'QR', 'JSON', 'ZIP', or filename...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("global_search_input")
            )
            Spacer(Modifier.height(8.dp))
            val suggestions = listOf("Image", "PDF", "QR", "JSON", "Base64", "ZIP", "Password")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { s ->
                    AssistChip(onClick = { query = s; viewModel.recordSearch(s) }, label = { Text(s) })
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (query.isBlank() && recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Searches", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        TextButton(onClick = { viewModel.clearRecentSearches() }) { Text("Clear") }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentSearches.forEach { r ->
                            AssistChip(onClick = { query = r.query }, label = { Text(r.query) })
                        }
                    }
                }
            }

            if (matchingTools.isNotEmpty()) {
                item { AuroxSectionHeader("Tools (${matchingTools.size})") }
                items(matchingTools, key = { it.id }) { tool ->
                    GlassCard(
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            if (query.isNotBlank()) viewModel.recordSearch(query)
                            onNavigate(tool.route)
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AuroxIconBadge(tool.icon, tool.accentColor, tool.title, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(tool.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(tool.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (matchingFiles.isNotEmpty()) {
                item { AuroxSectionHeader("Vault Files (${matchingFiles.size})") }
                items(matchingFiles, key = { it.id }) { f ->
                    GlassCard(contentPadding = PaddingValues(12.dp), onClick = { onNavigate(ToolRoutes.FILES) }) {
                        Text(f.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("${f.category} • ${AuroxRepository.formatBytes(f.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }

            if (matchingActivities.isNotEmpty()) {
                item { AuroxSectionHeader("Recent Activities (${matchingActivities.size})") }
                items(matchingActivities.take(10), key = { it.id }) { a ->
                    val route = ToolRegistry.byId(a.toolId)?.route ?: ToolRoutes.FILES
                    GlassCard(contentPadding = PaddingValues(12.dp), onClick = { onNavigate(route) }) {
                        Text(a.toolName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(a.summary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }

            if (query.isNotBlank() && matchingTools.isEmpty() && matchingFiles.isEmpty() && matchingActivities.isEmpty()) {
                item {
                    AuroxEmptyState(
                        title = "No Results for \"$query\"",
                        message = "Try another keyword such as PDF, WebP, QR, JSON, Hash, or import files into your vault.",
                        illustrationRes = R.drawable.img_empty_spark_1796211630314
                    )
                }
            }
        }
    }
}
