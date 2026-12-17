package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DownloadedEpisodeEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class KuroDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: KuroDatabase? = null

        fun getInstance(context: Context): KuroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KuroDatabase::class.java,
                    "kurostream_offline.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
