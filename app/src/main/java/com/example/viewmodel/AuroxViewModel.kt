package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ActivityEntity
import com.example.data.AuroxDatabase
import com.example.data.AuroxRepository
import com.example.data.FavoriteToolEntity
import com.example.data.FileSortOrder
import com.example.data.FolderEntity
import com.example.data.PreferencesRepository
import com.example.data.QrHistoryEntity
import com.example.data.RecentSearchEntity
import com.example.data.StorageOverview
import com.example.data.StoredFileEntity
import com.example.data.ToolkitStats
import com.example.data.UpdateChannel
import com.example.data.UserSettings
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import com.example.updater.DownloadProgress
import com.example.updater.GitHubUpdateEngine
import com.example.updater.ReleaseInfo
import com.example.updater.UpdateCheckResult
import com.example.updater.VerifiedApkDownload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class AuroxNotification(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val message: String,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val installedVersion: String, val latestRelease: ReleaseInfo?) : UpdateUiState
    data class Available(val release: ReleaseInfo, val installedVersion: String) : UpdateUiState
    data class Downloading(val release: ReleaseInfo, val progress: DownloadProgress) : UpdateUiState
    data class Downloaded(val release: ReleaseInfo, val verified: VerifiedApkDownload) : UpdateUiState
    data class Offline(val lastKnownVersion: String) : UpdateUiState
    data class Error(val message: String, val isRateLimited: Boolean = false) : UpdateUiState
}

class AuroxViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AuroxDatabase.getInstance(application)
    private val preferences = PreferencesRepository(application)
    val repository = AuroxRepository(application, database.auroxDao(), preferences)

    val settings: StateFlow<UserSettings> = preferences.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings()
    )

    val allFiles: StateFlow<List<StoredFileEntity>> = repository.allFiles.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allFolders: StateFlow<List<FolderEntity>> = repository.allFolders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recentActivities: StateFlow<List<ActivityEntity>> = repository.recentActivities.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val stats: StateFlow<ToolkitStats> = repository.stats.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ToolkitStats()
    )

    val favoriteTools: StateFlow<List<FavoriteToolEntity>> = repository.favoriteTools.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val qrHistory: StateFlow<List<QrHistoryEntity>> = repository.qrHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recentSearches: StateFlow<List<RecentSearchEntity>> = repository.recentSearches.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _storageOverview = MutableStateFlow(StorageOverview())
    val storageOverview: StateFlow<StorageOverview> = _storageOverview.asStateFlow()

    private val _notifications = MutableStateFlow<List<AuroxNotification>>(emptyList())
    val notifications: StateFlow<List<AuroxNotification>> = _notifications.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var downloadJob: Job? = null

    init {
        refreshStorage()
        maybeAutoCheckForUpdates()
    }

    fun refreshStorage() {
        viewModelScope.launch {
            _storageOverview.value = repository.computeStorageOverview()
        }
    }

    fun postNotification(title: String, message: String, isError: Boolean = false) {
        val item = AuroxNotification(title = title, message = message, isError = isError)
        _notifications.value = (listOf(item) + _notifications.value).take(30)
        _toastEvents.tryEmit(message)
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    // Settings updates
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { preferences.setAccentPreset(preset) }
    fun setAnimationsEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setAnimationsEnabled(enabled) }
    fun setLanguage(lang: String) = viewModelScope.launch { preferences.setLanguage(lang) }
    fun setDefaultSaveToVault(enabled: Boolean) = viewModelScope.launch { preferences.setDefaultSaveToVault(enabled) }
    fun setDefaultImageFormat(fmt: String) = viewModelScope.launch { preferences.setDefaultImageFormat(fmt) }
    fun setDefaultImageQuality(q: Int) = viewModelScope.launch { preferences.setDefaultImageQuality(q) }
    fun setFileSortOrder(order: FileSortOrder) = viewModelScope.launch { preferences.setFileSortOrder(order) }
    fun setHistoryRecordingEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setHistoryRecordingEnabled(enabled) }
    fun setAutoUpdateCheckEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setAutoUpdateCheckEnabled(enabled) }
    fun setUpdateChannel(channel: UpdateChannel) = viewModelScope.launch { preferences.setUpdateChannel(channel) }
    fun setGitHubRepo(owner: String, repo: String) = viewModelScope.launch {
        preferences.setGitHubRepository(owner, repo)
        postNotification("Repository Saved", "Update source set to $owner/$repo")
    }

    // File operations
    fun importFiles(uris: List<Uri>, folderId: Long? = null) {
        viewModelScope.launch {
            var count = 0
            uris.forEach { uri ->
                if (repository.importUriToVault(uri, folderId).isSuccess) count++
            }
            refreshStorage()
            if (count > 0) {
                postNotification("Files Imported", "Imported $count file${if (count > 1) "s" else ""} into local vault.")
            } else {
                postNotification("Import Failed", "Could not import selected file(s).", isError = true)
            }
        }
    }

    fun saveOutputToVault(
        file: File,
        displayName: String,
        mimeType: String,
        toolId: String,
        toolName: String,
        category: String,
        summary: String
    ) {
        viewModelScope.launch {
            val saved = repository.saveGeneratedFileToVault(file, displayName, mimeType)
            if (saved.isSuccess) {
                val entity = saved.getOrThrow()
                repository.logActivity(
                    toolId = toolId,
                    toolName = toolName,
                    category = category,
                    summary = summary,
                    outputFilePath = entity.localPath,
                    outputFileName = entity.name
                )
                refreshStorage()
                postNotification(toolName, "Saved ${entity.name} to AUROX Vault")
            } else {
                postNotification(toolName, saved.exceptionOrNull()?.message ?: "Save failed.", isError = true)
            }
        }
    }

    fun logToolActivity(toolId: String, toolName: String, category: String, summary: String) {
        viewModelScope.launch {
            repository.logActivity(toolId, toolName, category, summary)
        }
    }

    fun renameFile(file: StoredFileEntity, newName: String) {
        viewModelScope.launch {
            val res = repository.renameFile(file, newName)
            if (res.isSuccess) {
                postNotification("File Renamed", "Renamed to ${res.getOrThrow().name}")
            } else {
                postNotification("Rename Failed", res.exceptionOrNull()?.message ?: "Error", isError = true)
            }
        }
    }

    fun deleteFile(file: StoredFileEntity) {
        viewModelScope.launch {
            repository.deleteFile(file)
            refreshStorage()
            postNotification("File Deleted", "Removed ${file.name}")
        }
    }

    fun toggleFileFavorite(file: StoredFileEntity) {
        viewModelScope.launch { repository.toggleFileFavorite(file) }
    }

    fun moveFileToFolder(file: StoredFileEntity, folderId: Long?) {
        viewModelScope.launch { repository.moveFileToFolder(file, folderId) }
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            val res = repository.createFolder(name)
            if (res.isSuccess) postNotification("Folder Created", "Created folder \"$name\"")
            else postNotification("Folder Error", res.exceptionOrNull()?.message ?: "Invalid name", isError = true)
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            postNotification("Folder Removed", "Folder removed (files kept in All Files)")
        }
    }

    fun exportFileToUri(sourcePath: String, targetUri: Uri) {
        viewModelScope.launch {
            val res = repository.exportFileToUri(sourcePath, targetUri)
            if (res.isSuccess) postNotification("Export Complete", "File exported successfully.")
            else postNotification("Export Failed", res.exceptionOrNull()?.message ?: "Export failed.", isError = true)
        }
    }

    fun buildShareIntent(file: File, mimeType: String): Intent = repository.buildShareIntent(file, mimeType)

    // Favorites & Search
    fun toggleFavoriteTool(toolId: String) {
        viewModelScope.launch {
            repository.toggleFavoriteTool(toolId, favoriteTools.value)
        }
    }

    fun reorderFavoriteTool(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.reorderFavoriteTool(favoriteTools.value, fromIndex, toIndex)
        }
    }

    fun saveQrHistory(entry: QrHistoryEntity) {
        viewModelScope.launch {
            repository.saveQrHistory(entry)
            repository.logActivity(
                toolId = "qr_generator",
                toolName = "QR Code Generator",
                category = "QR",
                summary = "Generated ${entry.qrType} QR: ${entry.label}"
            )
        }
    }

    fun setQrFavorite(id: Long, fav: Boolean) = viewModelScope.launch { repository.setQrFavorite(id, fav) }
    fun deleteQrHistory(id: Long) = viewModelScope.launch { repository.deleteQrHistory(id) }
    fun recordSearch(query: String) = viewModelScope.launch { repository.recordSearch(query) }
    fun clearRecentSearches() = viewModelScope.launch { repository.clearRecentSearches() }
    fun clearHistory() = viewModelScope.launch {
        repository.clearHistory()
        postNotification("History Cleared", "Recent activity log has been cleared.")
    }

    // Storage Management
    fun clearTemporaryFiles() = viewModelScope.launch {
        val freed = repository.clearTemporaryFiles()
        refreshStorage()
        postNotification("Temp Files Cleared", "Freed ${AuroxRepository.formatBytes(freed)}")
    }

    fun clearAppCache() = viewModelScope.launch {
        val freed = repository.clearAllCache()
        refreshStorage()
        postNotification("Cache Cleared", "Freed ${AuroxRepository.formatBytes(freed)}")
    }

    fun clearAllData() = viewModelScope.launch {
        repository.clearAllApplicationData()
        refreshStorage()
        postNotification("Data Reset", "All local vault files, history, and preferences were cleared.")
    }

    // GitHub Release & In-App Update Engine
    private fun maybeAutoCheckForUpdates() {
        viewModelScope.launch {
            val s = preferences.settings.first()
            if (!s.autoUpdateCheckEnabled) return@launch
            val sixHoursMs = 6L * 60L * 60L * 1000L
            if (System.currentTimeMillis() - s.lastUpdateCheckMs < sixHoursMs) return@launch
            checkForUpdates(manual = false)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch {
            val s = preferences.settings.first()
            _updateState.value = UpdateUiState.Checking
            val result = GitHubUpdateEngine.checkForUpdate(
                context = getApplication(),
                owner = s.githubOwner,
                repo = s.githubRepo,
                channel = s.updateChannel,
                lastKnownVersion = s.lastKnownLatestVersion
            )
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    preferences.recordUpdateCheck(System.currentTimeMillis(), result.release.versionName)
                    _updateState.value = UpdateUiState.Available(result.release, result.installedVersion)
                    if (manual || s.skippedVersion != result.release.versionName) {
                        _showUpdateDialog.value = true
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    val latestVer = result.latestRelease?.versionName ?: BuildConfig.VERSION_NAME
                    preferences.recordUpdateCheck(System.currentTimeMillis(), latestVer)
                    _updateState.value = UpdateUiState.UpToDate(result.installedVersion, result.latestRelease)
                    if (manual) postNotification("Software Updates", "AUROX v${result.installedVersion} is up to date.")
                }
                is UpdateCheckResult.Offline -> {
                    _updateState.value = UpdateUiState.Offline(result.lastKnownVersion)
                    if (manual) postNotification("Offline", "No internet connection for update check.", isError = true)
                }
                is UpdateCheckResult.Error -> {
                    _updateState.value = UpdateUiState.Error(result.message, result.isRateLimited)
                    if (manual) postNotification("Update Check", result.message, isError = true)
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun skipUpdateVersion(versionName: String) {
        viewModelScope.launch {
            preferences.setSkippedVersion(versionName)
            _showUpdateDialog.value = false
            postNotification("Update Skipped", "Skipped reminder for v$versionName")
        }
    }

    fun startApkDownload(release: ReleaseInfo) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(release, DownloadProgress(0L, release.apkSizeBytes, 0))
            try {
                val res = GitHubUpdateEngine.downloadAndVerifyApk(
                    release = release,
                    cacheDir = repository.updateCacheDir
                ) { progress ->
                    _updateState.value = UpdateUiState.Downloading(release, progress)
                }
                if (res.isSuccess) {
                    val verified = res.getOrThrow()
                    _updateState.value = UpdateUiState.Downloaded(release, verified)
                    postNotification(
                        "Update Ready",
                        if (verified.checksumVerified) "AUROX ${release.tagName} verified via SHA-256."
                        else "AUROX ${release.tagName} downloaded and ready."
                    )
                } else {
                    val msg = res.exceptionOrNull()?.message ?: "APK download failed."
                    _updateState.value = UpdateUiState.Error(msg)
                    postNotification("Download Failed", msg, isError = true)
                }
            } catch (_: CancellationException) {
                _updateState.value = UpdateUiState.Available(release, BuildConfig.VERSION_NAME)
                postNotification("Download Cancelled", "APK download was cancelled.")
            }
        }
    }

    fun cancelApkDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }
}
