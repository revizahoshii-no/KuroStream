package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AnimeDonghuaSeries
import com.example.data.model.EpisodeItem
import com.example.data.model.LevelingSystem
import com.example.data.model.LikeRecord
import com.example.data.model.SeriesComment
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryRecord
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class XpAwardResult(
    val xpGained: Long,
    val newLevel: Int,
    val leveledUp: Boolean,
    val rankTitle: String,
    val message: String,
)

class UserStreamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun unwrapAndLogError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String?,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeLikes(userId: String): Flow<List<LikeRecord>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/likes"
        emitAll(
            db.collection("users").document(userId).collection("likes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LikeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSubscriptions(userId: String): Flow<List<SubscriptionRecord>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/subscriptions"
        emitAll(
            db.collection("users").document(userId).collection("subscriptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SubscriptionRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryRecord>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/watchHistory"
        emitAll(
            db.collection("users").document(userId).collection("watchHistory")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchHistoryRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSeriesComments(seriesId: String): Flow<List<SeriesComment>> = flow {
        val uid = requireUserId()
        val path = "series/$seriesId/comments"
        emitAll(
            db.collection("series").document(seriesId).collection("comments")
                .whereEqualTo("seriesId", seriesId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SeriesComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String, avatarUrl: String?): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val cleanName = displayName.trim().ifBlank { "Penonton Kuro" }.take(60)
            val cleanAvatar = avatarUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            val existing = userRef.get().await()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "xp" to 0L,
                    "level" to 1L,
                    "rankTitle" to "Murid Sekte",
                    "episodesWatchedCount" to 0L,
                    "likesCount" to 0L,
                    "commentsCount" to 0L,
                    "subscriptionsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanAvatar != null) {
                    payload["avatarUrl"] = cleanAvatar
                }
                userRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanAvatar != null) {
                    updates["avatarUrl"] = cleanAvatar
                }
                userRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(series: AnimeDonghuaSeries): Result<Pair<Boolean, XpAwardResult?>> {
        var docPath = "users/unknown/likes/${series.id}"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("users").document(uid)
                .collection("likes").document(series.id)
            val userRef = db.collection("users").document(uid)
            docPath = likeRef.path

            val outcome = db.runTransaction { tx ->
                val likeSnap = tx.get(likeRef)
                val userSnap = tx.get(userRef)
                val currentXp = userSnap.getLong("xp") ?: 0L
                val currentLikes = userSnap.getLong("likesCount") ?: 0L
                val prevLevelInfo = LevelingSystem.calculateLevelInfo(currentXp)

                if (likeSnap.exists()) {
                    tx.delete(likeRef)
                    val nextLikes = (currentLikes - 1L).coerceAtLeast(0L)
                    if (userSnap.exists()) {
                        tx.update(
                            userRef,
                            mapOf(
                                "likesCount" to nextLikes,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    Pair(false, null)
                } else {
                    tx.set(
                        likeRef,
                        mapOf(
                            "userId" to uid,
                            "seriesId" to series.id,
                            "seriesTitle" to series.title.take(120),
                            "category" to series.category.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    val newXp = currentXp + LevelingSystem.XP_LIKE_SERIES
                    val nextLevelInfo = LevelingSystem.calculateLevelInfo(newXp)
                    if (userSnap.exists()) {
                        tx.update(
                            userRef,
                            mapOf(
                                "xp" to newXp,
                                "level" to nextLevelInfo.level.toLong(),
                                "rankTitle" to nextLevelInfo.rankTitle,
                                "likesCount" to (currentLikes + 1L),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    Pair(
                        true,
                        XpAwardResult(
                            xpGained = LevelingSystem.XP_LIKE_SERIES,
                            newLevel = nextLevelInfo.level,
                            leveledUp = nextLevelInfo.level > prevLevelInfo.level,
                            rankTitle = nextLevelInfo.rankTitle,
                            message = "+${LevelingSystem.XP_LIKE_SERIES} XP • Menyukai ${series.title}",
                        ),
                    )
                }
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscription(series: AnimeDonghuaSeries): Result<Pair<Boolean, XpAwardResult?>> {
        var docPath = "users/unknown/subscriptions/${series.id}"
        return try {
            val uid = requireUserId()
            val subRef = db.collection("users").document(uid)
                .collection("subscriptions").document(series.id)
            val userRef = db.collection("users").document(uid)
            docPath = subRef.path

            val outcome = db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val userSnap = tx.get(userRef)
                val currentXp = userSnap.getLong("xp") ?: 0L
                val currentSubs = userSnap.getLong("subscriptionsCount") ?: 0L
                val prevLevelInfo = LevelingSystem.calculateLevelInfo(currentXp)

                if (subSnap.exists()) {
                    tx.delete(subRef)
                    val nextSubs = (currentSubs - 1L).coerceAtLeast(0L)
                    if (userSnap.exists()) {
                        tx.update(
                            userRef,
                            mapOf(
                                "subscriptionsCount" to nextSubs,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    Pair(false, null)
                } else {
                    tx.set(
                        subRef,
                        mapOf(
                            "userId" to uid,
                            "seriesId" to series.id,
                            "seriesTitle" to series.title.take(120),
                            "category" to series.category.name,
                            "totalEpisodes" to series.episodes.size.toLong().coerceAtLeast(1L),
                            "notifyNewEpisode" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    val newXp = currentXp + LevelingSystem.XP_SUBSCRIBE_SERIES
                    val nextLevelInfo = LevelingSystem.calculateLevelInfo(newXp)
                    if (userSnap.exists()) {
                        tx.update(
                            userRef,
                            mapOf(
                                "xp" to newXp,
                                "level" to nextLevelInfo.level.toLong(),
                                "rankTitle" to nextLevelInfo.rankTitle,
                                "subscriptionsCount" to (currentSubs + 1L),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    Pair(
                        true,
                        XpAwardResult(
                            xpGained = LevelingSystem.XP_SUBSCRIBE_SERIES,
                            newLevel = nextLevelInfo.level,
                            leveledUp = nextLevelInfo.level > prevLevelInfo.level,
                            rankTitle = nextLevelInfo.rankTitle,
                            message = "+${LevelingSystem.XP_SUBSCRIBE_SERIES} XP • Subscribe ${series.title}",
                        ),
                    )
                }
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSubscriptionNotification(seriesId: String, notify: Boolean): Result<Unit> {
        var docPath = "users/unknown/subscriptions/$seriesId"
        return try {
            val uid = requireUserId()
            val subRef = db.collection("users").document(uid)
                .collection("subscriptions").document(seriesId)
            docPath = subRef.path
            subRef.update(
                mapOf(
                    "notifyNewEpisode" to notify,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWatchProgress(
        series: AnimeDonghuaSeries,
        episode: EpisodeItem,
        positionMs: Long,
        durationMs: Long,
        markCompleted: Boolean,
    ): Result<XpAwardResult?> {
        val episodeKey = "${series.id}_${episode.id}"
        var docPath = "users/unknown/watchHistory/$episodeKey"
        return try {
            val uid = requireUserId()
            val historyRef = db.collection("users").document(uid)
                .collection("watchHistory").document(episodeKey)
            val userRef = db.collection("users").document(uid)
            docPath = historyRef.path

            val safePos = positionMs.coerceIn(0L, 86_400_000L)
            val safeDur = durationMs.coerceIn(0L, 86_400_000L)

            val award = db.runTransaction { tx ->
                val histSnap = tx.get(historyRef)
                val userSnap = tx.get(userRef)

                val alreadyCompleted = histSnap.getBoolean("completed") ?: false
                val alreadyAwarded = histSnap.getBoolean("xpAwarded") ?: false
                val nowCompleted = alreadyCompleted || markCompleted
                val shouldAwardXp = nowCompleted && !alreadyAwarded

                if (!histSnap.exists()) {
                    tx.set(
                        historyRef,
                        mapOf(
                            "userId" to uid,
                            "seriesId" to series.id,
                            "episodeId" to episode.id,
                            "episodeNumber" to episode.number.toLong(),
                            "seriesTitle" to series.title.take(120),
                            "episodeTitle" to episode.title.take(120),
                            "positionMs" to safePos,
                            "durationMs" to safeDur,
                            "completed" to nowCompleted,
                            "xpAwarded" to shouldAwardXp,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    tx.update(
                        historyRef,
                        mapOf(
                            "positionMs" to safePos,
                            "durationMs" to safeDur,
                            "completed" to nowCompleted,
                            "xpAwarded" to (alreadyAwarded || shouldAwardXp),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                if (shouldAwardXp && userSnap.exists()) {
                    val currentXp = userSnap.getLong("xp") ?: 0L
                    val currentWatched = userSnap.getLong("episodesWatchedCount") ?: 0L
                    val prevInfo = LevelingSystem.calculateLevelInfo(currentXp)
                    val newXp = currentXp + LevelingSystem.XP_WATCH_EPISODE
                    val nextInfo = LevelingSystem.calculateLevelInfo(newXp)
                    tx.update(
                        userRef,
                        mapOf(
                            "xp" to newXp,
                            "level" to nextInfo.level.toLong(),
                            "rankTitle" to nextInfo.rankTitle,
                            "episodesWatchedCount" to (currentWatched + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    XpAwardResult(
                        xpGained = LevelingSystem.XP_WATCH_EPISODE,
                        newLevel = nextInfo.level,
                        leveledUp = nextInfo.level > prevInfo.level,
                        rankTitle = nextInfo.rankTitle,
                        message = "+${LevelingSystem.XP_WATCH_EPISODE} XP • Episode ${episode.number} selesai!",
                    )
                } else {
                    null
                }
            }.await()

            Result.success(award)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun postComment(
        seriesId: String,
        episodeNumber: Int?,
        authorName: String,
        authorLevel: Int,
        authorRank: String,
        rawText: String,
    ): Result<XpAwardResult> {
        var docPath = "series/$seriesId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = rawText.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 500) {
                "Komentar harus antara 1 sampai 500 karakter."
            }
            val cleanAuthor = authorName.trim().ifBlank { "Penonton Kuro" }.take(60)
            val cleanRank = authorRank.trim().ifBlank { "Murid Sekte" }.take(40)
            val safeLevel = authorLevel.coerceIn(1, 999).toLong()

            val commentRef = db.collection("series").document(seriesId)
                .collection("comments").document()
            val userRef = db.collection("users").document(uid)
            docPath = commentRef.path

            val award = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)

                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "seriesId" to seriesId,
                    "authorName" to cleanAuthor,
                    "authorLevel" to safeLevel,
                    "authorRank" to cleanRank,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (episodeNumber != null && episodeNumber >= 0) {
                    payload["episodeNumber"] = episodeNumber.toLong()
                }
                tx.set(commentRef, payload)

                val currentXp = userSnap.getLong("xp") ?: 0L
                val currentComments = userSnap.getLong("commentsCount") ?: 0L
                val prevInfo = LevelingSystem.calculateLevelInfo(currentXp)
                val newXp = currentXp + LevelingSystem.XP_POST_COMMENT
                val nextInfo = LevelingSystem.calculateLevelInfo(newXp)
                if (userSnap.exists()) {
                    tx.update(
                        userRef,
                        mapOf(
                            "xp" to newXp,
                            "level" to nextInfo.level.toLong(),
                            "rankTitle" to nextInfo.rankTitle,
                            "commentsCount" to (currentComments + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                XpAwardResult(
                    xpGained = LevelingSystem.XP_POST_COMMENT,
                    newLevel = nextInfo.level,
                    leveledUp = nextInfo.level > prevInfo.level,
                    rankTitle = nextInfo.rankTitle,
                    message = "+${LevelingSystem.XP_POST_COMMENT} XP • Komentar terkirim",
                )
            }.await()

            Result.success(award)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(seriesId: String, commentId: String): Result<Unit> {
        var docPath = "series/$seriesId/comments/$commentId"
        return try {
            requireUserId()
            require(commentId.isNotBlank()) { "ID komentar kosong" }
            val commentRef = db.collection("series").document(seriesId)
                .collection("comments").document(commentId)
            docPath = commentRef.path
            commentRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun awardDownloadXp(): Result<XpAwardResult?> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path

            val award = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) return@runTransaction null
                val currentXp = userSnap.getLong("xp") ?: 0L
                val prevInfo = LevelingSystem.calculateLevelInfo(currentXp)
                val newXp = currentXp + LevelingSystem.XP_DOWNLOAD_EPISODE
                val nextInfo = LevelingSystem.calculateLevelInfo(newXp)
                tx.update(
                    userRef,
                    mapOf(
                        "xp" to newXp,
                        "level" to nextInfo.level.toLong(),
                        "rankTitle" to nextInfo.rankTitle,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                XpAwardResult(
                    xpGained = LevelingSystem.XP_DOWNLOAD_EPISODE,
                    newLevel = nextInfo.level,
                    leveledUp = nextInfo.level > prevInfo.level,
                    rankTitle = nextInfo.rankTitle,
                    message = "+${LevelingSystem.XP_DOWNLOAD_EPISODE} XP • Unduhan offline selesai!",
                )
            }.await()

            Result.success(award)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
