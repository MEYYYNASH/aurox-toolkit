package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stored_files")
data class StoredFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val extension: String,
    val mimeType: String,
    val sizeBytes: Long,
    val localPath: String,
    val category: String, // IMAGE, PDF, DOCUMENT, ARCHIVE, OTHER
    val folderId: Long? = null,
    val isFavorite: Boolean = false,
    val importedAt: Long = System.currentTimeMillis(),
    val lastModified: Long = System.currentTimeMillis()
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val toolName: String,
    val category: String, // IMAGE, PDF, QR, TEXT, FILE, DEV, ARCHIVE, MORE
    val summary: String,
    val outputFilePath: String? = null,
    val outputFileName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_tools")
data class FavoriteToolEntity(
    @PrimaryKey val toolId: String,
    val sortOrder: Int = 0,
    val pinnedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "qr_history")
data class QrHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val qrType: String,
    val label: String,
    val payload: String,
    val fgColorHex: String,
    val bgColorHex: String,
    val errorCorrection: String,
    val cornerStyle: String,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)
