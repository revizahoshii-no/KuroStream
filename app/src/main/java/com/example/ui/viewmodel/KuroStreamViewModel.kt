package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.CatalogRepository
import com.example.data.local.DownloadedEpisodeEntity
import com.example.data.model.AnimeDonghuaSeries
import com.example.data.model.EpisodeItem
import com.example.data.model.LevelInfo
import com.example.data.model.LevelingSystem
import com.example.data.model.LikeRecord
import com.example.data.model.SeriesComment
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryRecord
import com.example.data.remote.EpisodeDownloadManager
import com.example.data.remote.UserStreamRepository
import com.example.data.remote.XpAwardResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class KuroStreamViewModel(
    private val repository: UserStreamRepository,
    private val downloadManager: EpisodeDownloadManager,
    private val currentUserId: String,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _activeSeriesId = MutableStateFlow<String?>(null)
    val activeSeriesId: StateFlow<String?> = _activeSeriesId.asStateFlow()

    val catalog: List<AnimeDonghuaSeries> = CatalogRepository.allSeries

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", root)
            emit(UiState.Error(root.message ?: "Gagal memuat profil"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val likesState: StateFlow<UiState<List<LikeRecord>>> = repository.observeLikes(currentUserId)
        .map<List<LikeRecord>, UiState<List<LikeRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing likes", root)
            emit(UiState.Error(root.message ?: "Gagal memuat daftar suka"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val subscriptionsState: StateFlow<UiState<List<SubscriptionRecord>>> =
        repository.observeSubscriptions(currentUserId)
            .map<List<SubscriptionRecord>, UiState<List<SubscriptionRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing subscriptions", root)
                emit(UiState.Error(root.message ?: "Gagal memuat langganan"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val watchHistoryState: StateFlow<UiState<List<WatchHistoryRecord>>> =
        repository.observeWatchHistory(currentUserId)
            .map<List<WatchHistoryRecord>, UiState<List<WatchHistoryRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing watch history", root)
                emit(UiState.Error(root.message ?: "Gagal memuat riwayat tontonan"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val downloadsState: StateFlow<List<DownloadedEpisodeEntity>> =
        downloadManager.observeDownloads()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList(),
            )

    val commentsState: StateFlow<UiState<List<SeriesComment>>> = _activeSeriesId
        .flatMapLatest { seriesId ->
            if (seriesId.isNullOrBlank()) {
                flowOf<UiState<List<SeriesComment>>>(UiState.Success(emptyList()))
            } else {
                repository.observeSeriesComments(seriesId)
                    .map<List<SeriesComment>, UiState<List<SeriesComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing comments for $seriesId", root)
                        emit(UiState.Error(root.message ?: "Gagal memuat komentar"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            val name = user?.displayName ?: "Penonton Kuro"
            val photo = user?.photoUrl?.toString()
            repository.ensureUserProfile(name, photo).onFailure { err ->
                _events.tryEmit("Sinkronisasi profil tertunda: ${err.localizedMessage ?: "offline"}")
            }
        }
    }

    fun selectSeriesForComments(seriesId: String) {
        _activeSeriesId.value = seriesId
    }

    fun currentLevelInfo(): LevelInfo {
        val profile = (profileState.value as? UiState.Success)?.data
        return LevelingSystem.calculateLevelInfo(profile?.xp ?: 0L)
    }

    fun toggleLike(series: AnimeDonghuaSeries) {
        viewModelScope.launch {
            repository.toggleLike(series)
                .onSuccess { (liked, award) ->
                    if (award != null) {
                        emitAwardEvent(award)
                    } else if (!liked) {
                        _events.tryEmit("Dihapus dari daftar Suka")
                    }
                }
                .onFailure {
                    _events.tryEmit("Gagal memperbarui Suka: ${it.localizedMessage ?: "Coba lagi"}")
                }
        }
    }

    fun toggleSubscribe(series: AnimeDonghuaSeries) {
        viewModelScope.launch {
            repository.toggleSubscription(series)
                .onSuccess { (subscribed, award) ->
                    if (award != null) {
                        emitAwardEvent(award)
                    } else if (!subscribed) {
                        _events.tryEmit("Berhenti subscribe ${series.title}")
                    }
                }
                .onFailure {
                    _events.tryEmit("Gagal memperbarui Subscribe: ${it.localizedMessage ?: "Coba lagi"}")
                }
        }
    }

    fun toggleNotify(seriesId: String, notify: Boolean) {
        viewModelScope.launch {
            repository.updateSubscriptionNotification(seriesId, notify)
                .onFailure {
                    _events.tryEmit("Gagal mengubah notifikasi episode")
                }
        }
    }

    fun saveWatchProgress(
        series: AnimeDonghuaSeries,
        episode: EpisodeItem,
        positionMs: Long,
        durationMs: Long,
        markCompleted: Boolean,
    ) {
        viewModelScope.launch {
            repository.saveWatchProgress(series, episode, positionMs, durationMs, markCompleted)
                .onSuccess { award ->
                    if (award != null) emitAwardEvent(award)
                }
                .onFailure { err ->
                    Log.w(TAG, "Gagal menyimpan progres tontonan", err)
                }
        }
    }

    fun postComment(seriesId: String, episodeNumber: Int?, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            _events.tryEmit("Komentar tidak boleh kosong")
            return
        }
        val profile = (profileState.value as? UiState.Success)?.data
        val levelInfo = LevelingSystem.calculateLevelInfo(profile?.xp ?: 0L)
        val authorName = profile?.displayName?.ifBlank { null }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Penonton Kuro"

        viewModelScope.launch {
            repository.postComment(
                seriesId = seriesId,
                episodeNumber = episodeNumber,
                authorName = authorName,
                authorLevel = levelInfo.level,
                authorRank = levelInfo.rankTitle,
                rawText = trimmed,
            ).onSuccess { award ->
                emitAwardEvent(award)
            }.onFailure { err ->
                _events.tryEmit("Gagal mengirim komentar: ${err.localizedMessage ?: "Coba lagi"}")
            }
        }
    }

    fun deleteComment(seriesId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(seriesId, commentId)
                .onSuccess { _events.tryEmit("Komentar dihapus") }
                .onFailure { _events.tryEmit("Gagal menghapus komentar") }
        }
    }

    fun downloadEpisode(series: AnimeDonghuaSeries, episode: EpisodeItem) {
        _events.tryEmit("Mengunduh ${series.title} Ep ${episode.number}...")
        downloadManager.startDownload(series, episode) {
            viewModelScope.launch {
                repository.awardDownloadXp().onSuccess { award ->
                    if (award != null) emitAwardEvent(award)
                }
            }
        }
    }

    fun deleteOrCancelDownload(episodeKey: String) {
        downloadManager.cancelOrDeleteDownload(episodeKey)
        _events.tryEmit("Unduhan dihapus dari perangkat")
    }

    private fun emitAwardEvent(award: XpAwardResult) {
        val levelBanner = if (award.leveledUp) {
            "NAIK LEVEL! Lv.${award.newLevel} ${award.rankTitle} (${award.message})"
        } else {
            award.message
        }
        _events.tryEmit(levelBanner)
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "KuroStreamVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
