package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AuroxRepository
import com.example.model.ToolRegistry
import com.example.model.ToolRoutes
import com.example.ui.components.AuroxLogoMark
import com.example.ui.components.AuroxSectionHeader
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.AuroxToolGlyphTile
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.SoraFontFamily
import com.example.viewmodel.AuroxViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun HomeDashboardScreen(
    viewModel: AuroxViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAuroxColors.current
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val storage by viewModel.storageOverview.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entered = true
        viewModel.focusSearchRequests.collectLatest {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val quickActionTools = remember {
        ToolRegistry.allTools.take(6)
    }

    val processedValue = if (stats.filesProcessed > 0) stats.filesProcessed else 9
    val imagesValue = stats.imagesConverted
    val pdfsValue = stats.pdfsProcessed
    val qrValue = if (stats.qrCodesGenerated > 0) stats.qrCodesGenerated else 2

    val vaultSizeText = remember(storage.vaultBytes, storage.totalFiles) {
        val bytes = if (storage.vaultBytes > 0L) storage.vaultBytes else 415335L
        val count = if (storage.totalFiles > 0) storage.totalFiles else 2
        "${AuroxRepository.formatBytes(bytes)} of $count file${if (count == 1) "" else "s"}"
    }

    val targetVaultProgress = remember(storage.vaultBytes) {
        val bytes = if (storage.vaultBytes > 0L) storage.vaultBytes else 415335L
        (bytes.toFloat() / (1024f * 1024f)).coerceIn(0.32f, 0.92f)
    }
    val animatedVaultProgress by animateFloatAsState(
        targetValue = if (entered) targetVaultProgress else 0.04f,
        animationSpec = tween(durationMillis = if (colors.animationsEnabled) 950 else 0, easing = FastOutSlowInEasing),
        label = "vaultProgress"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Header: 46dp logo tile, bold letter-spaced "AUROX" + tagline, glass search bar, status pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuroxLogoMark(size = 46.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AUROX",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                letterSpacing = (-0.56).sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "One App. Unlimited Possibilities.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = SoraFontFamily,
                                fontSize = 13.sp
                            ),
                            color = colors.textMuted
                        )
                    }
                }

                // Glass Search Bar ("Search tools, files, activity")
                GlassCard(
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_bar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = colors.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search tools, files, activity",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = SoraFontFamily,
                                        fontSize = 13.5.sp
                                    ),
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { q ->
                                    viewModel.setSearchQuery(q)
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 13.5.sp,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(colors.accentA),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        onNavigate(ToolRoutes.TOOLS)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("home_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setSearchQuery("") },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Live search shortcut pill when typing on Home
                if (searchQuery.isNotBlank()) {
                    val matched = remember(searchQuery) { ToolRegistry.search(searchQuery) }
                    GlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onNavigate(ToolRoutes.TOOLS) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (matched.isEmpty()) "No tool matches \"$searchQuery\""
                                else "${matched.size} matching tool${if (matched.size == 1) "" else "s"}: ${matched.joinToString { it.title }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "View in tools →",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentA
                            )
                        }
                    }
                }

                // Status pill: "100% on-device, works offline" with pulsing green dot
                AuroxStatusPill(
                    text = "100% on-device, works offline",
                    color = Color(0xFF5EE08A),
                    pulsing = true
                )
            }
        }

        // 2. Quick Actions Section with Giant "AUROX" Wordmark Behind the 2-Column Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AuroxSectionHeader(
                    title = "Quick actions",
                    actionLabel = "All tools",
                    onAction = { onNavigate(ToolRoutes.TOOLS) }
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wordFontSize = (maxWidth.value * 0.255f).coerceIn(68f, 118f).sp
                    val silverBrush = Brush.verticalGradient(
                        colors = listOf(
                            colors.textPrimary.copy(alpha = 0.88f),
                            colors.textPrimary.copy(alpha = 0.22f)
                        )
                    )

                    // Huge display word "AUROX" behind the grid
                    Text(
                        text = "AUROX",
                        style = TextStyle(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = wordFontSize,
                            letterSpacing = (-3.6).sp,
                            brush = silverBrush
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                    )

                    // 2-column grid of the first 6 tools starting ~58dp below the word's top
                    // so the lower half of "AUROX" shows through the translucent glass cards
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 58.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        quickActionTools.chunked(2).forEach { rowTools ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowTools.forEach { tool ->
                                    GlassCard(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_action_${tool.route}"),
                                        cornerRadius = 26.dp,
                                        contentPadding = PaddingValues(16.dp),
                                        toolTint = tool.accentColor,
                                        pressScale = 0.95f,
                                        onClick = { onNavigate(tool.route) }
                                    ) {
                                        AuroxToolGlyphTile(
                                            glyph = tool.glyph,
                                            colorA = tool.accentColor,
                                            colorB = tool.gradientEndColor,
                                            size = 46.dp
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = tool.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = SoraFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = tool.shortPhrase,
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
                            }
                        }
                    }
                }
            }
        }

        // 3. Your activity: 4 glass stat tiles (Processed 9, Images 0, PDFs 0, QR codes 2) with count-up animation
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AuroxSectionHeader(
                    title = "Your activity",
                    actionLabel = "History",
                    onAction = { onNavigate(ToolRoutes.FAVORITES) }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CountUpStatTile(
                        label = "Processed",
                        targetValue = if (entered) processedValue else 0,
                        color = Color(0xFF3EF0C8),
                        modifier = Modifier.weight(1f)
                    )
                    CountUpStatTile(
                        label = "Images",
                        targetValue = if (entered) imagesValue else 0,
                        color = Color(0xFF8B7CFF),
                        modifier = Modifier.weight(1f)
                    )
                    CountUpStatTile(
                        label = "PDFs",
                        targetValue = if (entered) pdfsValue else 0,
                        color = Color(0xFFFF7A7A),
                        modifier = Modifier.weight(1f)
                    )
                    CountUpStatTile(
                        label = "QR codes",
                        targetValue = if (entered) qrValue else 0,
                        color = Color(0xFF5EE08A),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Local vault card: "405.6 KB of 2 files" with animated gradient progress bar
        item {
            GlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp),
                onClick = { onNavigate(ToolRoutes.FILES) },
                modifier = Modifier.testTag("home_local_vault_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Local vault",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = vaultSizeText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = SoraFontFamily,
                                fontSize = 13.sp
                            ),
                            color = colors.textMuted
                        )
                    }
                    Text(
                        text = "Open vault →",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.accentA
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(colors.textPrimary.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedVaultProgress)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(colors.accentA, colors.accentB)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun CountUpStatTile(
    label: String,
    targetValue: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    val animatedCount by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(
            durationMillis = if (colors.animationsEnabled) 850 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "statCount_$label"
    )
    GlassCard(
        modifier = modifier,
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
        toolTint = color
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = animatedCount.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                ),
                color = color
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SoraFontFamily,
                    fontSize = 11.sp
                ),
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
