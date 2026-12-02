package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AuroxRepository
import com.example.model.ToolRegistry
import com.example.model.ToolRoutes
import com.example.ui.components.AuroxIconBadge
import com.example.ui.components.AuroxLogoMark
import com.example.ui.components.AuroxSectionHeader
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.viewmodel.AuroxViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class QuickActionEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val route: String
)

@Composable
fun HomeDashboardScreen(
    viewModel: AuroxViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAuroxColors.current
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val storage by viewModel.storageOverview.collectAsStateWithLifecycle()
    val activities by viewModel.recentActivities.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteTools.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    var showNotificationsDialog by remember { mutableStateOf(false) }

    val quickActions = remember {
        listOf(
            QuickActionEntry("Image Tools", "Convert & Resize", ToolRegistry.byId("image_toolkit")!!.icon, Color(0xFF06B6D4), ToolRoutes.TOOL_IMAGE),
            QuickActionEntry("PDF Studio", "Merge & Organize", ToolRegistry.byId("pdf_toolkit")!!.icon, Color(0xFFEF4444), ToolRoutes.TOOL_PDF),
            QuickActionEntry("QR Generator", "PNG & SVG", ToolRegistry.byId("qr_generator")!!.icon, Color(0xFF6366F1), ToolRoutes.TOOL_QR),
            QuickActionEntry("Text Tools", "20 Utilities", ToolRegistry.byId("text_toolkit")!!.icon, Color(0xFF38BDF8), ToolRoutes.TOOL_TEXT),
            QuickActionEntry("File Manager", "Local Vault", Icons.Rounded.Folder, Color(0xFF14B8A6), ToolRoutes.FILES),
            QuickActionEntry("JSON Studio", "Format & Tree", ToolRegistry.byId("json_tools")!!.icon, Color(0xFFF59E0B), ToolRoutes.TOOL_JSON)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Liquid Glass Hero Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(colors.accentPrimary.copy(alpha = 0.5f), colors.accentSecondary.copy(alpha = 0.35f))),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_aurox_hero_1796211627448),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF080B14).copy(alpha = 0.52f),
                                    Color(0xFF080B14).copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuroxLogoMark(size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AUROX",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "One App. Unlimited Possibilities.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        IconButton(
                            onClick = { onNavigate(ToolRoutes.SEARCH) },
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Global Search", tint = Color.White)
                        }
                        IconButton(
                            onClick = { showNotificationsDialog = true },
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (notifications.isNotEmpty()) {
                                        Badge(containerColor = colors.accentSecondary) {
                                            Text(notifications.size.coerceAtMost(9).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = { onNavigate(ToolRoutes.SETTINGS) },
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                            .clickable { onNavigate(ToolRoutes.SEARCH) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Search tools, files, or recent activities...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    AuroxStatusPill("100% Local Offline Processing", Color(0xFF22C55E))
                }
            }
        }

        // A. Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AuroxSectionHeader(
                    title = "Quick Actions",
                    actionLabel = "All Tools",
                    onAction = { onNavigate(ToolRoutes.TOOLS) }
                )
                quickActions.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { qa ->
                            GlassCard(
                                modifier = Modifier.weight(1f).testTag("quick_action_${qa.route}"),
                                contentPadding = PaddingValues(14.dp),
                                onClick = { onNavigate(qa.route) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AuroxIconBadge(qa.icon, qa.color, qa.title, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            qa.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            qa.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pinned Favorites (if user pinned any)
        if (favorites.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuroxSectionHeader(
                        title = "Pinned Favorites",
                        actionLabel = "Manage",
                        onAction = { onNavigate(ToolRoutes.FAVORITES) }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favorites, key = { it.toolId }) { fav ->
                            val tool = ToolRegistry.byId(fav.toolId) ?: return@items
                            GlassCard(
                                modifier = Modifier.width(156.dp),
                                contentPadding = PaddingValues(12.dp),
                                accentBorder = tool.accentColor,
                                onClick = { onNavigate(tool.route) }
                            ) {
                                AuroxIconBadge(tool.icon, tool.accentColor, tool.title, size = 36.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(tool.shortTitle, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1)
                                Text(tool.category.title, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Real Activity Statistics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AuroxSectionHeader(title = "Local Activity Statistics")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile("Processed", stats.filesProcessed.toString(), colors.accentPrimary, Modifier.weight(1f))
                    StatTile("Images", stats.imagesConverted.toString(), colors.accentSecondary, Modifier.weight(1f))
                    StatTile("PDFs", stats.pdfsProcessed.toString(), Color(0xFFEF4444), Modifier.weight(1f))
                    StatTile("QR Codes", stats.qrCodesGenerated.toString(), colors.success, Modifier.weight(1f))
                }
            }
        }

        // Storage Overview
        item {
            GlassCard(onClick = { onNavigate(ToolRoutes.FILES) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AuroxIconBadge(Icons.Rounded.Storage, colors.highlight, "Storage", size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Local Vault Storage", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                "${storage.totalFiles} file(s) • ${AuroxRepository.formatBytes(storage.vaultBytes)} used",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    AuroxStatusPill("Cache: ${AuroxRepository.formatBytes(storage.cacheBytes)}", colors.accentSecondary)
                }
            }
        }

        // Recent Activities
        item {
            AuroxSectionHeader(
                title = "Recent Activities",
                actionLabel = "History",
                onAction = { onNavigate(ToolRoutes.FAVORITES) }
            )
        }

        if (activities.isEmpty()) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = colors.textSecondary)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "No activity recorded yet. Convert an image, edit a PDF, or generate a QR code to see real local stats and history here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        } else {
            val timeFmt = SimpleDateFormat("MMM dd • HH:mm", Locale.getDefault())
            items(activities.take(6), key = { it.id }) { act ->
                val toolRoute = ToolRegistry.byId(act.toolId)?.route ?: ToolRoutes.FILES
                GlassCard(contentPadding = PaddingValues(12.dp), onClick = { onNavigate(toolRoute) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(act.toolName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                act.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            timeFmt.format(Date(act.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.highlight
                        )
                    }
                }
            }
        }

        // Complete Toolkit Preview
        item {
            AuroxSectionHeader(
                title = "Explore All Modules",
                actionLabel = "Browse",
                onAction = { onNavigate(ToolRoutes.TOOLS) }
            )
        }

        items(ToolRegistry.allTools.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { tool ->
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onNavigate(tool.route) }
                    ) {
                        AuroxIconBadge(tool.icon, tool.accentColor, tool.title, size = 38.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(tool.shortTitle, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tool.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    // Notification Center Modal
    if (showNotificationsDialog) {
        val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = colors.cardElevated,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notification Center", color = colors.textPrimary)
                    if (notifications.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearNotifications() }) { Text("Clear") }
                    }
                }
            },
            text = {
                if (notifications.isEmpty()) {
                    Text("No recent operation notifications.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        notifications.take(8).forEach { n ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (n.isError) colors.error else colors.success)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("${n.title} • ${fmt.format(Date(n.timestamp))}", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val colors = LocalAuroxColors.current
    GlassCard(modifier = modifier, contentPadding = PaddingValues(10.dp), accentBorder = color) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
        }
    }
}
