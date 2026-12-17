package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloaded_episodes ORDER BY createdAtMillis DESC")
    fun observeAllDownloads(): Flow<List<DownloadedEpisodeEntity>>

    @Query("SELECT * FROM downloaded_episodes WHERE episodeKey = :episodeKey LIMIT 1")
    suspend fun getByKey(episodeKey: String): DownloadedEpisodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedEpisodeEntity)

    @Query(
        "UPDATE downloaded_episodes SET downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, status = :status WHERE episodeKey = :episodeKey"
    )
    suspend fun updateProgress(
        episodeKey: String,
        downloadedBytes: Long,
        totalBytes: Long,
        status: String,
    )

    @Query("DELETE FROM downloaded_episodes WHERE episodeKey = :episodeKey")
    suspend fun deleteByKey(episodeKey: String)
}
