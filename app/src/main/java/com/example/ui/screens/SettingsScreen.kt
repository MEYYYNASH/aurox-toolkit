package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.AuroxRepository
import com.example.data.FileSortOrder
import com.example.ui.components.AuroxConfirmDialog
import com.example.ui.components.AuroxIconBadge
import com.example.ui.components.AuroxLogoMark
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.GlassCard
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AuroxViewModel

@Composable
fun SettingsScreen(
    viewModel: AuroxViewModel,
    onOpenSoftwareUpdates: () -> Unit
) {
    val colors = LocalAuroxColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storage by viewModel.storageOverview.collectAsStateWithLifecycle()

    var showResetDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshStorage()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.bgPrimary),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Text("Customize appearance, local storage, privacy, and GitHub updates.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }

        // 1. Appearance
        item {
            GlassCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                Text("Theme Mode", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_mode_${mode.id}")
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = settings.accentPreset == preset
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(preset.primary)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) colors.textPrimary else colors.glassBorder,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setAccentPreset(preset) }
                                .testTag("accent_${preset.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SettingSwitchRow(
                    title = "Interface Animations",
                    subtitle = "Smooth Liquid Glass transitions and reveals",
                    checked = settings.animationsEnabled,
                    onCheckedChange = { viewModel.setAnimationsEnabled(it) }
                )
            }
        }

        // 2. General
        item {
            GlassCard {
                Text("General & Defaults", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                Text("Language", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("English", "Español", "Français", "Deutsch", "日本語").forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { viewModel.setLanguage(lang) },
                            label = { Text(lang) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SettingSwitchRow(
                    title = "Auto-Save Outputs to Vault",
                    subtitle = "Automatically keep converted images & PDFs in File Manager",
                    checked = settings.defaultSaveToVault,
                    onCheckedChange = { viewModel.setDefaultSaveToVault(it) }
                )
                Spacer(Modifier.height(10.dp))
                Text("Default Image Format", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("WEBP", "PNG", "JPG").forEach { fmt ->
                        FilterChip(
                            selected = settings.defaultImageFormat.equals(fmt, true),
                            onClick = { viewModel.setDefaultImageFormat(fmt) },
                            label = { Text(fmt) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Default Image Quality: ${settings.defaultImageQuality}%", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Slider(
                    value = settings.defaultImageQuality.toFloat(),
                    onValueChange = { viewModel.setDefaultImageQuality(it.toInt()) },
                    valueRange = 20f..100f
                )
                Spacer(Modifier.height(6.dp))
                Text("Default File Sorting", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FileSortOrder.entries.forEach { order ->
                        FilterChip(
                            selected = settings.fileSortOrder == order,
                            onClick = { viewModel.setFileSortOrder(order) },
                            label = { Text(order.label) }
                        )
                    }
                }
            }
        }

        // 3. Storage
        item {
            GlassCard {
                Text("Local Storage Management", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    AuroxStatusPill("Vault: ${AuroxRepository.formatBytes(storage.vaultBytes)}", colors.accentPrimary)
                    AuroxStatusPill("Cache: ${AuroxRepository.formatBytes(storage.cacheBytes)}", colors.accentSecondary)
                    AuroxStatusPill("${storage.totalFiles} Files", colors.highlight)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { viewModel.clearTemporaryFiles() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Temp")
                    }
                    OutlinedButton(
                        onClick = { viewModel.clearAppCache() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Clear Cache") }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear All Application Data", color = colors.error)
                }
            }
        }

        // 4. Privacy
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AuroxIconBadge(Icons.Rounded.Shield, colors.success, "Privacy", size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Privacy & Local Processing", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Zero tracking • No accounts • Offline-first", style = MaterialTheme.typography.bodySmall, color = colors.success)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "All image conversions, PDF edits, QR codes, ZIP archives, and text/developer utilities execute directly on your device. AUROX uses Android's zero-permission Photo Picker and Storage Access Framework—never requesting broad storage permissions or uploading private files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                SettingSwitchRow(
                    title = "Record Tool & File History",
                    subtitle = "Save local recent activities for quick dashboard stats",
                    checked = settings.historyRecordingEnabled,
                    onCheckedChange = { viewModel.setHistoryRecordingEnabled(it) }
                )
            }
        }

        // 5. About AUROX & Software Updates
        item {
            GlassCard(accentBorder = colors.accentSecondary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AuroxLogoMark(size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("AUROX Digital Toolkit", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall, color = colors.highlight)
                        Text("One App. Unlimited Possibilities.", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
                Spacer(Modifier.height(14.dp))

                // Software Updates Row (Settings > About AUROX > Software Updates)
                GlassCard(
                    contentPadding = PaddingValues(12.dp),
                    onClick = onOpenSoftwareUpdates,
                    modifier = Modifier.testTag("settings_software_updates_row")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        AuroxIconBadge(Icons.Rounded.SystemUpdate, colors.accentSecondary, "Software Updates", size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Software Updates", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                "GitHub Releases • ${settings.updateChannel.label} channel",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showLicensesDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Credits & Open-Source Licenses")
                }
            }
        }
    }

    if (showResetDialog) {
        AuroxConfirmDialog(
            title = "Clear All AUROX Data?",
            message = "This will permanently delete all local vault files, folders, history, favorites, and reset preferences to defaults.",
            confirmLabel = "Erase All",
            destructive = true,
            onConfirm = {
                viewModel.clearAllData()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = colors.cardElevated,
            title = { Text("Open-Source Licenses & Credits", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AUROX is crafted with Kotlin & Jetpack Compose.", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Text("• AndroidX Core, Lifecycle, Navigation, Room, DataStore (Apache 2.0)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("• Jetpack Compose & Material 3 (Apache 2.0)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("• Retrofit, OkHttp & Moshi by Square (Apache 2.0)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("• Coil Image Loading (Apache 2.0)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("• Fonts: Plus Jakarta Sans, Inter & JetBrains Mono (SIL OFL 1.1)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalAuroxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
