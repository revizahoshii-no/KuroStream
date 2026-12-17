package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Penonton",
    val avatarUrl: String? = null,
    val xp: Long = 0L,
    val level: Long = 1L,
    val rankTitle: String = "Murid Sekte",
    val episodesWatchedCount: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val subscriptionsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LikeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seriesId: String = "",
    val seriesTitle: String = "",
    val category: String = SeriesCategory.ANIME.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seriesId: String = "",
    val seriesTitle: String = "",
    val category: String = SeriesCategory.ANIME.name,
    val totalEpisodes: Long = 1L,
    val notifyNewEpisode: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seriesId: String = "",
    val episodeId: String = "",
    val episodeNumber: Long = 1L,
    val seriesTitle: String = "",
    val episodeTitle: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    val xpAwarded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SeriesComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seriesId: String = "",
    val episodeNumber: Long? = null,
    val authorName: String = "",
    val authorLevel: Long = 1L,
    val authorRank: String = "Murid Sekte",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
