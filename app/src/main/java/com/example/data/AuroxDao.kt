package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ToolkitStats(
    val filesProcessed: Int = 0,
    val imagesConverted: Int = 0,
    val pdfsProcessed: Int = 0,
    val qrCodesGenerated: Int = 0
)

@Dao
interface AuroxDao {
    // Stored Files
    @Query("SELECT * FROM stored_files ORDER BY importedAt DESC")
    fun observeAllFiles(): Flow<List<StoredFileEntity>>

    @Query("SELECT * FROM stored_files WHERE id = :id LIMIT 1")
    suspend fun getFileById(id: Long): StoredFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: StoredFileEntity): Long

    @Update
    suspend fun updateFile(file: StoredFileEntity)

    @Delete
    suspend fun deleteFile(file: StoredFileEntity)

    @Query("DELETE FROM stored_files")
    suspend fun clearAllFiles()

    // Folders
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderById(id: Long)

    @Query("UPDATE stored_files SET folderId = NULL WHERE folderId = :folderId")
    suspend fun detachFilesFromFolder(folderId: Long)

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    // Activities & Real Statistics
    @Query("SELECT * FROM activities ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT COUNT(*) FROM activities")
    fun observeTotalProcessedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM activities WHERE category = 'IMAGE'")
    fun observeImagesConvertedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM activities WHERE category = 'PDF'")
    fun observePdfsProcessedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM activities WHERE category = 'QR'")
    fun observeQrGeneratedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity): Long

    @Query("DELETE FROM activities")
    suspend fun clearActivities()

    // Favorite Tools
    @Query("SELECT * FROM favorite_tools ORDER BY sortOrder ASC, pinnedAt ASC")
    fun observeFavoriteTools(): Flow<List<FavoriteToolEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteTool(fav: FavoriteToolEntity)

    @Query("DELETE FROM favorite_tools WHERE toolId = :toolId")
    suspend fun removeFavoriteTool(toolId: String)

    @Update
    suspend fun updateFavoriteTools(favorites: List<FavoriteToolEntity>)

    @Query("DELETE FROM favorite_tools")
    suspend fun clearFavoriteTools()

    // QR History
    @Query("SELECT * FROM qr_history ORDER BY createdAt DESC LIMIT 50")
    fun observeQrHistory(): Flow<List<QrHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQrHistory(entry: QrHistoryEntity): Long

    @Query("UPDATE qr_history SET isFavorite = :fav WHERE id = :id")
    suspend fun setQrFavorite(id: Long, fav: Boolean)

    @Query("DELETE FROM qr_history WHERE id = :id")
    suspend fun deleteQrHistory(id: Long)

    @Query("DELETE FROM qr_history")
    suspend fun clearQrHistory()

    // Recent Searches
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 10")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearch(search: RecentSearchEntity)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()
}
