package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StoredFileEntity::class,
        FolderEntity::class,
        ActivityEntity::class,
        FavoriteToolEntity::class,
        QrHistoryEntity::class,
        RecentSearchEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AuroxDatabase : RoomDatabase() {
    abstract fun auroxDao(): AuroxDao

    companion object {
        @Volatile
        private var INSTANCE: AuroxDatabase? = null

        fun getInstance(context: Context): AuroxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuroxDatabase::class.java,
                    "aurox_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
