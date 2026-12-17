package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedEpisodeEntity
import com.example.data.model.AnimeDonghuaSeries
import com.example.data.model.EpisodeItem
import com.example.data.model.SeriesComment
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryRecord
import com.example.ui.components.CommentCard
import com.example.ui.components.CommentComposer
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    series: AnimeDonghuaSeries,
    episode: EpisodeItem,
    currentUserId: String,
    isLiked: Boolean,
    isSubscribed: Boolean,
    downloadEntity: DownloadedEpisodeEntity?,
    watchHistoryRecord: WatchHistoryRecord?,
    commentsState: UiState<List<SeriesComment>>,
    onActivateComments: (String) -> Unit,
    onSelectEpisode: (EpisodeItem) -> Unit,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onDownloadEpisode: () -> Unit,
    onDeleteOrCancelDownload: () -> Unit,
    onSaveWatchProgress: (positionMs: Long, durationMs: Long, markCompleted: Boolean) -> Unit,
    onPostComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }

    LaunchedEffect(series.id) {
        onActivateComments(series.id)
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var commentDraft by remember { mutableStateOf("") }
    var hasAutoClaimed by remember(episode.id) {
        mutableStateOf(watchHistoryRecord?.xpAwarded == true)
    }

    val offlineFile = remember(downloadEntity) {
        if (downloadEntity?.status == DownloadStatus.COMPLETED.name) {
            val f = File(downloadEntity.localFilePath)
            if (f.exists() && f.length() > 0L) f else null
        } else null
    }
    val isPlayingOffline = offlineFile != null
    val mediaUri = remember(episode.videoUrl, offlineFile) {
        if (offlineFile != null) Uri.fromFile(offlineFile) else Uri.parse(episode.videoUrl)
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(mediaUri) {
        exoPlayer.setMediaItem(MediaItem.fromUri(mediaUri))
        val resumeMs = watchHistoryRecord?.positionMs ?: 0L
        if (resumeMs > 3000L && watchHistoryRecord?.completed != true) {
            exoPlayer.seekTo(resumeMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
    }

    // Periodic progress tracking & automatic completion XP at 80%
    LaunchedEffect(exoPlayer, episode.id) {
        while (isActive) {
            delay(3000L)
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (dur > 0L && pos > 0L) {
                val reachedThreshold = (pos.toFloat() / dur.toFloat()) >= 0.8f
                val shouldComplete = reachedThreshold && !hasAutoClaimed
                if (shouldComplete) hasAutoClaimed = true
                onSaveWatchProgress(pos, dur, shouldComplete)
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !hasAutoClaimed) {
                    hasAutoClaimed = true
                    val dur = exoPlayer.duration.coerceAtLeast(1L)
                    onSaveWatchProgress(dur, dur, true)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (dur > 0L && pos > 0L) {
                onSaveWatchProgress(pos, dur, false)
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(isFullscreen) {
        activity?.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {}
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Video Player Surface
        Box(
            modifier = if (isFullscreen) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            },
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { playerView ->
                    playerView.player = exoPlayer
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Top overlay: Back + Mode Badge + Fullscreen toggle
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color(0x88000000),
                    shape = RoundedCornerShape(50),
                ) {
                    IconButton(
                        onClick = {
                            if (isFullscreen) isFullscreen = false else onBack()
                        },
                        modifier = Modifier.testTag("player_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = if (isPlayingOffline) Color(0xCC053D31) else Color(0xAA000000),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (isPlayingOffline) "MODE OFFLINE" else episode.qualityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPlayingOffline) MaterialTheme.colorScheme.tertiary else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = Color(0x88000000),
                        shape = RoundedCornerShape(50),
                    ) {
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.testTag("player_fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = "Layar penuh",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }

        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Title & Playback Utilities
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${series.title} — Episode ${episode.number}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${episode.title} • ${episode.durationLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        // Quick Seek & Speed Controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay10,
                                        contentDescription = "Mundur 10 detik",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forward10,
                                        contentDescription = "Maju 10 detik",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                                FilterChip(
                                    selected = playbackSpeed == speed,
                                    onClick = { playbackSpeed = speed },
                                    label = { Text("${speed}x", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                    ),
                                )
                            }
                        }

                        // Action Buttons Row (Like, Subscribe, Download, Complete +25 XP)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = onToggleLike,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("player_like_button"),
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isLiked) "Disukai" else "Suka")
                            }

                            OutlinedButton(
                                onClick = onToggleSubscribe,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (isSubscribed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("player_subscribe_button"),
                            ) {
                                Icon(
                                    imageVector = if (isSubscribed) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isSubscribed) "Subscribed" else "Subscribe")
                            }

                            OutlinedButton(
                                onClick = {
                                    when (downloadEntity?.status) {
                                        DownloadStatus.DOWNLOADING.name,
                                        DownloadStatus.COMPLETED.name -> onDeleteOrCancelDownload()
                                        else -> onDownloadEpisode()
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (isPlayingOffline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("player_download_button"),
                            ) {
                                when (downloadEntity?.status) {
                                    DownloadStatus.DOWNLOADING.name -> {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Batal")
                                    }
                                    DownloadStatus.COMPLETED.name -> {
                                        Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Offline")
                                    }
                                    else -> {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Unduh")
                                    }
                                }
                            }
                        }

                        if (!hasAutoClaimed) {
                            Button(
                                onClick = {
                                    hasAutoClaimed = true
                                    val pos = exoPlayer.currentPosition.coerceAtLeast(1L)
                                    val dur = exoPlayer.duration.coerceAtLeast(pos)
                                    onSaveWatchProgress(pos, dur, true)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.secondary,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("claim_episode_xp_button"),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Tandai Selesai & Klaim +25 XP")
                            }
                        }
                    }
                }

                // Episode Switcher
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Pilih Episode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(series.episodes, key = { it.id }) { ep ->
                                val selected = ep.id == episode.id
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(10.dp),
                                        )
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectEpisode(ep) },
                                ) {
                                    Text(
                                        text = "Ep ${ep.number}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Comments Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.comments_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        CommentComposer(
                            commentText = commentDraft,
                            onCommentTextChange = { commentDraft = it },
                            onSubmit = {
                                if (commentDraft.isNotBlank()) {
                                    onPostComment(commentDraft)
                                    commentDraft = ""
                                }
                            },
                        )
                    }
                }

                when (commentsState) {
                    is UiState.Loading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp))
                        }
                    }
                    is UiState.Error -> item {
                        Text(
                            text = commentsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    is UiState.Success -> {
                        if (commentsState.data.isEmpty()) {
                            item {
                                Text(
                                    text = "Belum ada komentar di seri ini. Mulai diskusi dan dapatkan +15 XP!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(commentsState.data, key = { it.id }) { comment ->
                                CommentCard(
                                    comment = comment,
                                    isOwnedByCurrentUser = comment.userId == currentUserId,
                                    onDelete = { onDeleteComment(comment.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
