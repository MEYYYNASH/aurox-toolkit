package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.AuroxRepository
import com.example.data.UpdateChannel
import com.example.ui.components.AuroxLogoMark
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.MonoFontFamily
import com.example.updater.ReleaseInfo
import com.example.viewmodel.AuroxViewModel
import com.example.viewmodel.UpdateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GITHUB_WORKFLOW_YAML = """
name: AUROX Android Release

on:
  push:
    branches:
      - main
      - master
    tags:
      - 'v*.*.*'
  workflow_dispatch:
    inputs:
      version_tag:
        description: 'Release version tag (e.g. v1.0.1)'
        required: true
        default: 'v1.0.1'

permissions:
  contents: write

jobs:
  release:
    name: Build and Publish AUROX APK
    runs-on: ubuntu-latest

    steps:
      - name: Checkout Repository
        uses: actions/checkout@v4

      - name: Setup Java 21
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'

      - name: Accept Android SDK Licenses
        run: |
          yes | "${'$'}{ANDROID_HOME}/cmdline-tools/latest/bin/sdkmanager" --licenses > /dev/null || true

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '9.3.1'

      - name: Determine Release Tag & Version
        run: |
          if [ -n "${'$'}{{ github.event.inputs.version_tag }}" ]; then
            RAW_TAG="${'$'}{{ github.event.inputs.version_tag }}"
          elif [[ "${'$'}{GITHUB_REF}" == refs/tags/v* ]]; then
            RAW_TAG="${'$'}{GITHUB_REF_NAME}"
          else
            RAW_TAG="v1.0.${'$'}{GITHUB_RUN_NUMBER}"
          fi
          VERSION="${'$'}{RAW_TAG#v}"
          echo "AUROX_TAG=${'$'}RAW_TAG" >> "${'$'}GITHUB_ENV"
          echo "AUROX_VERSION_NAME=${'$'}VERSION" >> "${'$'}GITHUB_ENV"
          echo "AUROX_VERSION_CODE=${'$'}GITHUB_RUN_NUMBER" >> "${'$'}GITHUB_ENV"

      - name: Prepare Signing Keystore
        env:
          KEYSTORE_BASE64: ${'$'}{{ secrets.ANDROID_KEYSTORE_BASE64 }}
        run: |
          if [ -n "${'$'}KEYSTORE_BASE64" ]; then
            echo "${'$'}KEYSTORE_BASE64" | base64 --decode > "${'$'}RUNNER_TEMP/aurox-release.jks"
            echo "KEYSTORE_PATH=${'$'}RUNNER_TEMP/aurox-release.jks" >> "${'$'}GITHUB_ENV"
          elif [ -f "debug.keystore.base64" ]; then
            base64 --decode debug.keystore.base64 > "debug.keystore"
          else
            keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
          fi

      - name: Build Signed APK
        env:
          STORE_PASSWORD: ${'$'}{{ secrets.ANDROID_KEYSTORE_PASSWORD }}
          KEY_PASSWORD: ${'$'}{{ secrets.ANDROID_KEY_PASSWORD }}
        run: |
          if [ -n "${'$'}STORE_PASSWORD" ] && [ -n "${'$'}KEYSTORE_PATH" ]; then
            gradle assembleRelease --no-daemon
            APK_PATH="app/build/outputs/apk/release/app-release.apk"
          else
            gradle assembleDebug --no-daemon
            APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
          fi
          mkdir -p release
          cp "${'$'}APK_PATH" "release/AUROX-${'$'}{AUROX_TAG}.apk"
          cd release
          sha256sum "AUROX-${'$'}{AUROX_TAG}.apk" > "AUROX-${'$'}{AUROX_TAG}.apk.sha256"

      - name: Publish GitHub Release
        uses: softprops/action-gh-release@v2
        with:
          tag_name: ${'$'}{{ env.AUROX_TAG }}
          name: AUROX ${'$'}{{ env.AUROX_TAG }}
          generate_release_notes: true
          prerelease: ${'$'}{{ contains(env.AUROX_TAG, '-') }}
          files: |
            release/AUROX-${'$'}{{ env.AUROX_TAG }}.apk
            release/AUROX-${'$'}{{ env.AUROX_TAG }}.apk.sha256
""".trimIndent()

@Composable
fun SoftwareUpdateScreen(
    viewModel: AuroxViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val colors = LocalAuroxColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    var ownerInput by remember(settings.githubOwner) { mutableStateOf(settings.githubOwner) }
    var repoInput by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()) }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            viewModel.postNotification("Browser Error", "Unable to open URL.", isError = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgPrimary)) {
        AuroxToolTopBar(
            title = "Software Updates",
            subtitle = "GitHub Releases Pipeline & SHA-256 Verification",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Version Status Card
            item {
                GlassCard(accentBorder = colors.accentSecondary) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuroxLogoMark(size = 64.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("AUROX Digital Toolkit", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AuroxStatusPill("v${BuildConfig.VERSION_NAME}", colors.accentPrimary)
                            AuroxStatusPill("Build ${BuildConfig.VERSION_CODE}", colors.accentSecondary)
                            AuroxStatusPill(settings.updateChannel.label, colors.highlight)
                        }
                        Spacer(Modifier.height(12.dp))
                        val lastChecked = if (settings.lastUpdateCheckMs > 0L) {
                            dateFormatter.format(Date(settings.lastUpdateCheckMs))
                        } else "Never checked"
                        Text(
                            "Last checked: $lastChecked",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        if (settings.lastKnownLatestVersion.isNotBlank()) {
                            Text(
                                "Last known release: v${settings.lastKnownLatestVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.highlight
                            )
                        }
                        Spacer(Modifier.height(14.dp))

                        // Dynamic Update State Panel
                        when (val state = updateState) {
                            UpdateUiState.Idle -> {
                                AuroxPrimaryButton(
                                    text = "Check for Updates",
                                    icon = Icons.Rounded.Refresh,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "check_updates_button",
                                    onClick = { viewModel.checkForUpdates(manual = true) }
                                )
                            }
                            UpdateUiState.Checking -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = colors.accentSecondary)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Connecting to GitHub Releases...", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                }
                            }
                            is UpdateUiState.UpToDate -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success)
                                    Spacer(Modifier.width(8.dp))
                                    Text("You're up to date (v${state.installedVersion})", style = MaterialTheme.typography.titleSmall, color = colors.success)
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { viewModel.checkForUpdates(manual = true) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Check Again") }
                                    state.latestRelease?.let { rel ->
                                        OutlinedButton(
                                            onClick = { openExternalUrl(rel.htmlUrl) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Release Notes") }
                                    }
                                }
                            }
                            is UpdateUiState.Available -> {
                                AuroxStatusPill("NEW UPDATE AVAILABLE: ${state.release.tagName}", colors.success)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Installed: v${state.installedVersion} → Latest: v${state.release.versionName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                if (state.release.apkSizeBytes > 0L) {
                                    Text(
                                        "APK Size: ${AuroxRepository.formatBytes(state.release.apkSizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    state.release.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                AuroxPrimaryButton(
                                    text = "Download & Verify APK",
                                    icon = Icons.Rounded.CloudDownload,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "download_update_apk_button",
                                    onClick = { viewModel.startApkDownload(state.release) }
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { openExternalUrl(state.release.htmlUrl) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Release on GitHub")
                                }
                            }
                            is UpdateUiState.Downloading -> {
                                Text(
                                    "Downloading ${state.release.tagName}...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { state.progress.percent / 100f },
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)),
                                    color = colors.accentSecondary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "${state.progress.percent}% • ${AuroxRepository.formatBytes(state.progress.bytesRead)} / ${AuroxRepository.formatBytes(state.progress.totalBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { viewModel.cancelApkDownload() }) {
                                    Text("Cancel Download")
                                }
                            }
                            is UpdateUiState.Downloaded -> {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = colors.success, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (state.verified.checksumVerified) "SHA-256 Verified & Ready" else "APK Downloaded",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.success
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "SHA-256: ${state.verified.computedSha256.take(24)}...",
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                    color = colors.textSecondary
                                )
                                Spacer(Modifier.height(12.dp))
                                AuroxPrimaryButton(
                                    text = "Open Official Release Page",
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { openExternalUrl(state.release.apkDownloadUrl ?: state.release.htmlUrl) }
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        val share = viewModel.buildShareIntent(state.verified.apkFile, "application/vnd.android.package-archive")
                                        context.startActivity(Intent.createChooser(share, "Share Verified AUROX APK"))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export / Share Verified APK")
                                }
                            }
                            is UpdateUiState.Installed -> {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Installed · AUROX ${state.versionName} is now running.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.success
                                )
                                Spacer(Modifier.height(10.dp))
                                AuroxPrimaryButton(
                                    text = "Check again",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { viewModel.checkForUpdates(manual = true) }
                                )
                            }
                            is UpdateUiState.Offline -> {
                                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = colors.warning)
                                Spacer(Modifier.height(6.dp))
                                Text("You are currently offline.", style = MaterialTheme.typography.titleSmall, color = colors.warning)
                                Text(
                                    if (state.lastKnownVersion.isNotBlank()) "Last known latest version: v${state.lastKnownVersion}"
                                    else "Connect to the internet to check GitHub Releases.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(onClick = { viewModel.checkForUpdates(manual = true) }) { Text("Retry") }
                            }
                            is UpdateUiState.Error -> {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.error)
                                Spacer(Modifier.height(6.dp))
                                Text(state.message, style = MaterialTheme.typography.bodySmall, color = colors.error, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(onClick = { viewModel.checkForUpdates(manual = true) }) { Text("Retry Check") }
                            }
                        }
                    }
                }
            }

            item {
                AuroxUpdateCheckCard(viewModel = viewModel)
            }

            // Channel & Auto-Check Settings
            item {
                GlassCard {
                    Text("Update Preferences", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Update Checking", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("Checks GitHub Releases every 6 hours on launch.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.autoUpdateCheckEnabled,
                            onCheckedChange = { viewModel.setAutoUpdateCheckEnabled(it) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Release Channel", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text("Stable excludes pre-releases. Beta includes preview builds.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UpdateChannel.entries.forEach { ch ->
                            FilterChip(
                                selected = settings.updateChannel == ch,
                                onClick = { viewModel.setUpdateChannel(ch) },
                                label = { Text(ch.label) }
                            )
                        }
                    }
                }
            }

            // GitHub Repository Configuration
            item {
                GlassCard {
                    Text("GitHub Release Source", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        "Public GitHub repository providing signed APK releases and .sha256 checksums. No personal access tokens are stored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ownerInput,
                            onValueChange = { ownerInput = it },
                            label = { Text("GitHub Owner") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = repoInput,
                            onValueChange = { repoInput = it },
                            label = { Text("Repository") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AuroxPrimaryButton(
                            text = "Save Source",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setGitHubRepo(ownerInput, repoInput) }
                        )
                        OutlinedButton(
                            onClick = { openExternalUrl("https://github.com/${ownerInput.trim()}/${repoInput.trim()}/releases") },
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("GitHub Releases")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(GITHUB_WORKFLOW_YAML))
                            viewModel.postNotification("Workflow Copied", "Copied .github/workflows/android-release.yml to clipboard.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy GitHub Actions Workflow YAML")
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    release: ReleaseInfo,
    installedVersion: String,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit
) {
    val colors = LocalAuroxColors.current
    AlertDialog(
        onDismissRequest = onLater,
        containerColor = colors.cardElevated,
        icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = colors.accentSecondary, modifier = Modifier.size(32.dp)) },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("New Update Found", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(release.tagName, style = MaterialTheme.typography.titleMedium, color = colors.highlight)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Current: v$installedVersion  •  Latest: v${release.versionName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                if (release.apkSizeBytes > 0L) {
                    Text(
                        "Download Size: ${AuroxRepository.formatBytes(release.apkSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Text("What's New:", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(release.releaseNotes.take(400), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        },
        confirmButton = {
            AuroxPrimaryButton(text = "Update Now", onClick = onUpdateNow)
        },
        dismissButton = {
            Row {
                TextButton(onClick = onSkip) { Text("Skip", color = colors.textSecondary) }
                TextButton(onClick = onLater) { Text("Later", color = colors.highlight) }
            }
        }
    )
}
