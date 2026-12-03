package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.GlassStyle
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.auroxDataStore: DataStore<Preferences> by preferencesDataStore(name = "aurox_preferences")

enum class UpdateChannel(val id: String, val label: String) {
    STABLE("stable", "Stable"),
    BETA("beta", "Beta");

    companion object {
        fun fromId(id: String): UpdateChannel = entries.firstOrNull { it.id == id } ?: STABLE
    }
}

enum class FileSortOrder(val id: String, val label: String) {
    DATE_DESC("date_desc", "Newest first"),
    NAME_ASC("name_asc", "Name (A-Z)"),
    SIZE_DESC("size_desc", "Largest first");

    companion object {
        fun fromId(id: String): FileSortOrder = entries.firstOrNull { it.id == id } ?: DATE_DESC
    }
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.MINT_VIOLET,
    val glassStyle: GlassStyle = GlassStyle.FROSTED,
    val animationsEnabled: Boolean = true,
    val language: String = "English",
    val defaultSaveToVault: Boolean = true,
    val defaultImageFormat: String = "WEBP",
    val defaultImageQuality: Int = 85,
    val fileSortOrder: FileSortOrder = FileSortOrder.DATE_DESC,
    val historyRecordingEnabled: Boolean = true,
    val autoUpdateCheckEnabled: Boolean = true,
    val updateChannel: UpdateChannel = UpdateChannel.STABLE,
    val githubOwner: String = "MEYYYNASH",
    val githubRepo: String = "aurox-toolkit",
    val lastUpdateCheckMs: Long = 0L,
    val lastKnownLatestVersion: String = "",
    val skippedVersion: String = "",
    val installedVersionName: String = "1.0.2",
    val installedVersionCode: Int = 2
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val GLASS_STYLE = stringPreferencesKey("glass_style")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val SAVE_TO_VAULT = booleanPreferencesKey("default_save_to_vault")
        val DEFAULT_IMG_FORMAT = stringPreferencesKey("default_image_format")
        val DEFAULT_IMG_QUALITY = intPreferencesKey("default_image_quality")
        val FILE_SORT_ORDER = stringPreferencesKey("file_sort_order")
        val HISTORY_RECORDING = booleanPreferencesKey("history_recording_enabled")
        val AUTO_UPDATE_CHECK = booleanPreferencesKey("auto_update_check_enabled")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel")
        val GITHUB_OWNER = stringPreferencesKey("github_owner")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val LAST_KNOWN_VERSION = stringPreferencesKey("last_known_latest_version")
        val SKIPPED_VERSION = stringPreferencesKey("skipped_version")
        val INSTALLED_VERSION_NAME = stringPreferencesKey("installed_version_name")
        val INSTALLED_VERSION_CODE = intPreferencesKey("installed_version_code")
    }

    val settings: Flow<UserSettings> = context.auroxDataStore.data
        .let { flow ->
            kotlinx.coroutines.flow.flow {
                try {
                    flow.collect { emit(it) }
                } catch (_: Exception) {
                    emit(androidx.datastore.preferences.core.emptyPreferences())
                }
            }
        }
        .map { prefs ->
            UserSettings(
                themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.id),
                accentPreset = AccentPreset.fromId(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.MINT_VIOLET.id),
                glassStyle = GlassStyle.fromId(prefs[Keys.GLASS_STYLE] ?: GlassStyle.FROSTED.id),
                animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
                language = prefs[Keys.LANGUAGE] ?: "English",
                defaultSaveToVault = prefs[Keys.SAVE_TO_VAULT] ?: true,
                defaultImageFormat = prefs[Keys.DEFAULT_IMG_FORMAT] ?: "WEBP",
                defaultImageQuality = prefs[Keys.DEFAULT_IMG_QUALITY] ?: 85,
                fileSortOrder = FileSortOrder.fromId(prefs[Keys.FILE_SORT_ORDER] ?: FileSortOrder.DATE_DESC.id),
                historyRecordingEnabled = prefs[Keys.HISTORY_RECORDING] ?: true,
                autoUpdateCheckEnabled = prefs[Keys.AUTO_UPDATE_CHECK] ?: true,
                updateChannel = UpdateChannel.fromId(prefs[Keys.UPDATE_CHANNEL] ?: UpdateChannel.STABLE.id),
                githubOwner = prefs[Keys.GITHUB_OWNER] ?: "MEYYYNASH",
                githubRepo = prefs[Keys.GITHUB_REPO] ?: "aurox-toolkit",
                lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
                lastKnownLatestVersion = prefs[Keys.LAST_KNOWN_VERSION] ?: "",
                skippedVersion = prefs[Keys.SKIPPED_VERSION] ?: "",
                installedVersionName = prefs[Keys.INSTALLED_VERSION_NAME] ?: "1.0.2",
                installedVersionCode = prefs[Keys.INSTALLED_VERSION_CODE] ?: 2
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) = update { it[Keys.THEME_MODE] = mode.id }
    suspend fun setAccentPreset(preset: AccentPreset) = update { it[Keys.ACCENT_PRESET] = preset.id }
    suspend fun setGlassStyle(style: GlassStyle) = update { it[Keys.GLASS_STYLE] = style.id }
    suspend fun setAnimationsEnabled(enabled: Boolean) = update { it[Keys.ANIMATIONS] = enabled }
    suspend fun setLanguage(language: String) = update { it[Keys.LANGUAGE] = language }
    suspend fun setDefaultSaveToVault(enabled: Boolean) = update { it[Keys.SAVE_TO_VAULT] = enabled }
    suspend fun setDefaultImageFormat(format: String) = update { it[Keys.DEFAULT_IMG_FORMAT] = format }
    suspend fun setDefaultImageQuality(quality: Int) = update { it[Keys.DEFAULT_IMG_QUALITY] = quality.coerceIn(10, 100) }
    suspend fun setFileSortOrder(order: FileSortOrder) = update { it[Keys.FILE_SORT_ORDER] = order.id }
    suspend fun setHistoryRecordingEnabled(enabled: Boolean) = update { it[Keys.HISTORY_RECORDING] = enabled }
    suspend fun setAutoUpdateCheckEnabled(enabled: Boolean) = update { it[Keys.AUTO_UPDATE_CHECK] = enabled }
    suspend fun setUpdateChannel(channel: UpdateChannel) = update { it[Keys.UPDATE_CHANNEL] = channel.id }
    suspend fun setInstalledVersion(versionName: String, versionCode: Int) = update {
        it[Keys.INSTALLED_VERSION_NAME] = versionName
        it[Keys.INSTALLED_VERSION_CODE] = versionCode
    }
    suspend fun setGitHubRepository(owner: String, repo: String) = update {
        it[Keys.GITHUB_OWNER] = owner.trim().ifEmpty { "MEYYYNASH" }
        it[Keys.GITHUB_REPO] = repo.trim().ifEmpty { "aurox-toolkit" }
    }
    suspend fun recordUpdateCheck(timestampMs: Long, latestVersion: String) = update {
        it[Keys.LAST_UPDATE_CHECK_MS] = timestampMs
        if (latestVersion.isNotBlank()) it[Keys.LAST_KNOWN_VERSION] = latestVersion
    }
    suspend fun setSkippedVersion(version: String) = update { it[Keys.SKIPPED_VERSION] = version }
    suspend fun clearAll() {
        context.auroxDataStore.edit { it.clear() }
    }

    private suspend fun update(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.auroxDataStore.edit(block)
    }
}
