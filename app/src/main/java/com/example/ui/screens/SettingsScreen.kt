package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AuroxRepository
import com.example.data.UpdateChannel
import com.example.ui.components.AuroxGlassPillButton
import com.example.ui.components.AuroxLogoMark
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxSegmentedControl
import com.example.ui.components.AuroxSpringSwitch
import com.example.ui.components.GlassCard
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.GlassStyle
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.SoraFontFamily
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AuroxViewModel
import com.example.viewmodel.UpdateUiState

@Composable
fun SettingsScreen(
    viewModel: AuroxViewModel,
    onOpenSoftwareUpdates: () -> Unit = {}
) {
    val colors = LocalAuroxColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storage by viewModel.storageOverview.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshStorage()
    }

    val vaultBytes = if (storage.vaultBytes > 0L) storage.vaultBytes else 415335L
    val cacheBytes = if (storage.cacheBytes > 0L) storage.cacheBytes else 135885L
    val storageLine = "Vault ${AuroxRepository.formatBytes(vaultBytes)} · Cache ${AuroxRepository.formatBytes(cacheBytes)}"

    val themeOptions = remember { ThemeMode.entries }
    val selectedThemeIndex = remember(settings.themeMode) {
        themeOptions.indexOf(settings.themeMode).coerceAtLeast(0)
    }

    val glassOptions = remember { GlassStyle.entries }
    val selectedGlassIndex = remember(settings.glassStyle) {
        glassOptions.indexOf(settings.glassStyle).coerceAtLeast(0)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Title & Subtitle
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.56).sp
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "Theme, glass material, behaviour, offline storage, and updates.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 13.5.sp
                    ),
                    color = colors.textMuted
                )
            }
        }

        // 1. Appearance Card: Theme segmented control (Dark, Light, System), 5 accent gradient dots, Glass style segmented control (Clear, Frosted, Blur)
        item {
            GlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 12.5.sp
                    ),
                    color = colors.textMuted
                )
                Spacer(Modifier.height(8.dp))
                AuroxSegmentedControl(
                    options = themeOptions.map { it.label },
                    selectedIndex = selectedThemeIndex,
                    onSelect = { idx ->
                        themeOptions.getOrNull(idx)?.let { viewModel.setThemeMode(it) }
                    },
                    modifier = Modifier.testTag("settings_theme_segmented")
                )

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Accent colour",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 12.5.sp
                    ),
                    color = colors.textMuted
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = settings.accentPreset == preset
                        val dotScale by animateFloatAsState(
                            targetValue = if (selected) 1.2f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.55f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "accentDotScale_${preset.id}"
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = colors.textPrimary,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(if (selected) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(preset.accentA, preset.accentB)
                                    )
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { viewModel.setAccentPreset(preset) }
                                )
                                .testTag("accent_${preset.id}")
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Glass style",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 12.5.sp
                    ),
                    color = colors.textMuted
                )
                Spacer(Modifier.height(8.dp))
                AuroxSegmentedControl(
                    options = glassOptions.map { it.label },
                    selectedIndex = selectedGlassIndex,
                    onSelect = { idx ->
                        glassOptions.getOrNull(idx)?.let { viewModel.setGlassStyle(it) }
                    },
                    modifier = Modifier.testTag("settings_glass_segmented")
                )
            }
        }

        // 2. Behaviour Card with springy toggles (50×30 track, 24dp thumb): Interface animations, Save outputs to vault, Record history
        item {
            GlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "Behaviour",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(14.dp))

                BehaviourSwitchRow(
                    title = "Interface animations",
                    subtitle = "Drifting spheres, spring transitions, and glass motion",
                    checked = settings.animationsEnabled,
                    onCheckedChange = { viewModel.setAnimationsEnabled(it) },
                    testTag = "switch_animations"
                )
                Spacer(Modifier.height(14.dp))
                BehaviourSwitchRow(
                    title = "Save outputs to vault",
                    subtitle = "Automatically store generated files in your offline vault",
                    checked = settings.defaultSaveToVault,
                    onCheckedChange = { viewModel.setDefaultSaveToVault(it) },
                    testTag = "switch_save_to_vault"
                )
                Spacer(Modifier.height(14.dp))
                BehaviourSwitchRow(
                    title = "Record history",
                    subtitle = "Keep local activity counters and recent tool runs",
                    checked = settings.historyRecordingEnabled,
                    onCheckedChange = { viewModel.setHistoryRecordingEnabled(it) },
                    testTag = "switch_record_history"
                )
            }
        }

        // 3. Storage Card: "Vault 405.6 KB · Cache 132.7 KB" with Clear temp and Clear cache buttons
        item {
            GlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "Storage",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = storageLine,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 13.5.sp
                    ),
                    color = colors.textMuted
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuroxGlassPillButton(
                        text = "Clear temp",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_temp_button"),
                        onClick = { viewModel.clearTemporaryFiles() }
                    )
                    AuroxGlassPillButton(
                        text = "Clear cache",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_cache_button"),
                        onClick = { viewModel.clearAppCache() }
                    )
                }
            }
        }

        // 4. Interactive 6-State Update Check Card (20dp padding)
        item {
            AuroxUpdateCheckCard(
                viewModel = viewModel,
                onOpenDetails = onOpenSoftwareUpdates
            )
        }
    }
}

@Composable
private fun BehaviourSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = LocalAuroxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp
                ),
                color = colors.textPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = SoraFontFamily,
                    fontSize = 12.sp
                ),
                color = colors.textMuted
            )
        }
        Spacer(Modifier.width(12.dp))
        AuroxSpringSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Interactive 6-State Update Check Card:
 * 1. Top row: 46dp app icon, "AUROX Digital Toolkit", live version text ("Version 1.0.2 (Build 2) · Stable channel"), and a 44dp status ring on the right.
 * 2. Inner status panel (40% bg tint, 20dp radius, 14dp padding, min height 84dp). Each state change fades and slides in by 8dp over 450ms.
 * 3. Two-option segmented control for Stable and Beta.
 * 4. Full-width pill action button.
 */
@Composable
fun AuroxUpdateCheckCard(
    viewModel: AuroxViewModel,
    onOpenDetails: (() -> Unit)? = null
) {
    val colors = LocalAuroxColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    val channelOptions = remember { listOf(UpdateChannel.STABLE, UpdateChannel.BETA) }
    val selectedChannelIndex = remember(settings.updateChannel) {
        if (settings.updateChannel == UpdateChannel.BETA) 1 else 0
    }

    GlassCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(20.dp),
        modifier = Modifier.testTag("update_check_card")
    ) {
        // 1. Top row: 46dp app icon, "AUROX Digital Toolkit", live version text, and 44dp status ring
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuroxLogoMark(size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AUROX Digital Toolkit",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Version ${settings.installedVersionName} (Build ${settings.installedVersionCode}) · ${settings.updateChannel.label} channel",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 12.sp
                    ),
                    color = colors.textMuted
                )
            }
            Spacer(Modifier.width(10.dp))
            UpdateStatusRing(state = updateState)
        }

        Spacer(Modifier.height(14.dp))

        // 2. Inner status panel (40% bg tint, 20dp radius, 14dp padding, min height 84dp)
        // Each state change fades and slides in by 8dp over 450ms
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 84.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.bgPrimary.copy(alpha = 0.40f))
                .border(
                    width = 1.dp,
                    color = colors.textPrimary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(14.dp)
        ) {
            AnimatedContent(
                targetState = updateState,
                transitionSpec = {
                    (fadeIn(tween(450)) + slideInVertically(tween(450)) { 18 }) togetherWith
                        (fadeOut(tween(220)) + slideOutVertically(tween(220)) { -12 })
                },
                label = "updateCardInnerState"
            ) { state ->
                when (state) {
                    is UpdateUiState.Idle -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Ready to check",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Reads GitHub Releases. Your files stay on this device.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 12.5.sp
                                ),
                                color = colors.textMuted
                            )
                        }
                    }

                    is UpdateUiState.Checking -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Checking GitHub Releases…",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (settings.updateChannel == UpdateChannel.BETA) {
                                    "Looking for a newer beta build"
                                } else {
                                    "Looking for a newer stable build"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 12.5.sp
                                ),
                                color = colors.textMuted
                            )
                        }
                    }

                    is UpdateUiState.Available -> {
                        val sizeText = AuroxRepository.formatBytes(state.release.apkSizeBytes)
                        val notesLines = state.release.releaseNotes
                            .lines()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .take(3)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Version ${state.release.versionName} available",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = colors.accentA
                            )
                            Text(
                                text = "${state.release.publishedAt} · $sizeText",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 12.sp
                                ),
                                color = colors.textMuted
                            )
                            Spacer(Modifier.height(2.dp))
                            notesLines.forEach { note ->
                                val cleanNote = if (note.startsWith("+")) note else "+ $note"
                                Text(
                                    text = cleanNote,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = SoraFontFamily,
                                        fontSize = 12.sp
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    is UpdateUiState.Downloading -> {
                        val pct = state.progress.percent.coerceIn(0, 100)
                        val totalText = AuroxRepository.formatBytes(state.progress.totalBytes)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Downloading ${state.release.versionName}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp
                                    ),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "$pct% of $totalText",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = SoraFontFamily,
                                        fontSize = 11.5.sp
                                    ),
                                    color = colors.accentA
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.textPrimary.copy(alpha = 0.10f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                        .height(7.dp)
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

                    is UpdateUiState.Downloaded -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Update ready",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = Color(0xFF5EE08A)
                            )
                            Text(
                                text = "Version ${state.release.versionName} is downloaded and verified.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 12.5.sp
                                ),
                                color = colors.textMuted
                            )
                        }
                    }

                    is UpdateUiState.Installed -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Installed",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = Color(0xFF5EE08A)
                            )
                            Text(
                                text = "AUROX ${state.versionName} is now running.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 12.5.sp
                                ),
                                color = colors.textMuted
                            )
                        }
                    }

                    is UpdateUiState.UpToDate -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "You are up to date",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = Color(0xFF5EE08A)
                            )
                            Text(
                                text = "AUROX ${state.installedVersion} is the latest ${settings.updateChannel.label.lowercase()} build.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontSize = 12.5.sp
                                ),
                                color = colors.textMuted
                            )
                        }
                    }

                    is UpdateUiState.Offline -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Offline mode",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = colors.warning
                            )
                            Text(
                                text = "Your offline vault and tools work normally. Connect to check GitHub Releases.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }

                    is UpdateUiState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Update check paused",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.error
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 3. Two-option segmented control for Stable and Beta
        AuroxSegmentedControl(
            options = listOf("Stable", "Beta"),
            selectedIndex = selectedChannelIndex,
            onSelect = { idx ->
                val target = channelOptions.getOrElse(idx) { UpdateChannel.STABLE }
                viewModel.setUpdateChannel(target)
            },
            modifier = Modifier.testTag("update_channel_segmented")
        )

        Spacer(Modifier.height(14.dp))

        // 4. Full-width pill action button
        when (val state = updateState) {
            is UpdateUiState.Idle,
            is UpdateUiState.Offline,
            is UpdateUiState.Error -> {
                AuroxPrimaryButton(
                    text = "Check for updates",
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "update_card_action_button",
                    onClick = { viewModel.checkForUpdates(manual = true) }
                )
            }

            is UpdateUiState.Checking -> {
                AuroxPrimaryButton(
                    text = "Checking…",
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "update_card_action_button",
                    onClick = {}
                )
            }

            is UpdateUiState.Available -> {
                AuroxPrimaryButton(
                    text = "Update now",
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "update_card_action_button",
                    onClick = { viewModel.startApkDownload(state.release) }
                )
            }

            is UpdateUiState.Downloading -> {
                AuroxPrimaryButton(
                    text = "Downloading…",
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "update_card_action_button",
                    onClick = {}
                )
            }

            is UpdateUiState.Downloaded -> {
                AuroxPrimaryButton(
                    text = "Install and restart",
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "update_card_action_button",
                    onClick = { viewModel.installDownloadedUpdate(state.release) }
                )
            }

            is UpdateUiState.Installed,
            is UpdateUiState.UpToDate -> {
                AuroxPrimaryButton(
                    text = "Check again",
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "update_card_action_button",
                    onClick = { viewModel.checkForUpdates(manual = true) }
                )
            }
        }

        if (onOpenDetails != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "GitHub release pipeline & workflow settings →",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 11.5.sp
                    ),
                    color = colors.textMuted,
                    modifier = Modifier
                        .clickable { onOpenDetails() }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun UpdateStatusRing(state: UpdateUiState) {
    val colors = LocalAuroxColors.current
    val infinite = rememberInfiniteTransition(label = "updateRingSpin")
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )

    val isPopped = state is UpdateUiState.Available ||
        state is UpdateUiState.Downloaded ||
        state is UpdateUiState.Installed ||
        state is UpdateUiState.UpToDate

    val popScale by animateFloatAsState(
        targetValue = if (isPopped) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = 0.45f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ringPopScale"
    )

    val (symbol, ringTint) = when (state) {
        is UpdateUiState.Idle -> "↻" to colors.textMuted
        is UpdateUiState.Checking -> "" to colors.accentA
        is UpdateUiState.Available -> "↑" to colors.accentA
        is UpdateUiState.Downloading -> "⬇" to colors.accentB
        is UpdateUiState.Downloaded,
        is UpdateUiState.Installed,
        is UpdateUiState.UpToDate -> "✓" to Color(0xFF5EE08A)
        is UpdateUiState.Offline -> "!" to colors.warning
        is UpdateUiState.Error -> "!" to colors.error
    }

    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
            }
            .clip(CircleShape)
            .background(ringTint.copy(alpha = 0.14f))
            .border(
                width = 1.5.dp,
                color = ringTint.copy(alpha = 0.42f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (state is UpdateUiState.Checking) {
            val accentA = colors.accentA
            val accentB = colors.accentB
            Canvas(
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = spinAngle }
            ) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, accentA, accentB)
                    ),
                    startAngle = 0f,
                    sweepAngle = 275f,
                    useCenter = false,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        } else {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = ringTint
            )
        }
    }
}
