package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DownloadStatus {
    DOWNLOADING,
    COMPLETED,
    FAILED,
}

@Entity(tableName = "downloaded_episodes")
data class DownloadedEpisodeEntity(
    @PrimaryKey val episodeKey: String,
    val seriesId: String,
    val episodeId: String,
    val episodeNumber: Int,
    val seriesTitle: String,
    val episodeTitle: String,
    val categoryName: String,
    val videoUrl: String,
    val localFilePath: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String,
    val createdAtMillis: Long,
)
