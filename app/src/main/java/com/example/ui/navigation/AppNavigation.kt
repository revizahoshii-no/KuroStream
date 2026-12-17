package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.catalog.CatalogRepository
import com.example.data.local.DownloadStatus
import com.example.data.local.KuroDatabase
import com.example.data.model.LevelingSystem
import com.example.data.model.UiState
import com.example.data.remote.EpisodeDownloadManager
import com.example.data.remote.UserStreamRepository
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.viewmodel.KuroStreamViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.Serializable

@Serializable
object RouteHome

@Serializable
object RouteExplore

@Serializable
object RouteLibrary

@Serializable
object RouteDownloads

@Serializable
object RouteProfile

@Serializable
data class RouteSeriesDetail(val seriesId: String)

@Serializable
data class RoutePlayer(val seriesId: String, val episodeId: String)

private data class TopLevelNavItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KuroStreamViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = UserStreamRepository(db)
                val localDb = KuroDatabase.getInstance(app)
                val downloadManager = EpisodeDownloadManager(app, localDb.downloadDao())
                KuroStreamViewModel(
                    repository = repo,
                    downloadManager = downloadManager,
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val likesState by viewModel.likesState.collectAsStateWithLifecycle()
    val subscriptionsState by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val watchHistoryState by viewModel.watchHistoryState.collectAsStateWithLifecycle()
    val downloads by viewModel.downloadsState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val levelInfo = remember(profile?.xp) {
        LevelingSystem.calculateLevelInfo(profile?.xp ?: 0L)
    }
    val likedIds = remember(likesState) {
        (likesState as? UiState.Success)?.data?.map { it.seriesId }?.toSet() ?: emptySet()
    }
    val subscribedIds = remember(subscriptionsState) {
        (subscriptionsState as? UiState.Success)?.data?.map { it.seriesId }?.toSet() ?: emptySet()
    }
    val historyList = remember(watchHistoryState) {
        (watchHistoryState as? UiState.Success)?.data ?: emptyList()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val topLevelItems = remember {
        listOf(
            TopLevelNavItem(RouteHome, "Beranda", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            TopLevelNavItem(RouteExplore, "Jelajah", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
            TopLevelNavItem(RouteLibrary, "Koleksi", Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks, "nav_library"),
            TopLevelNavItem(RouteDownloads, "Unduhan", Icons.Rounded.CloudDownload, Icons.Outlined.CloudDownload, "nav_downloads"),
            TopLevelNavItem(RouteProfile, "Profil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevel = currentDestination?.let { dest ->
        dest.hasRoute<RouteHome>() ||
            dest.hasRoute<RouteExplore>() ||
            dest.hasRoute<RouteLibrary>() ||
            dest.hasRoute<RouteDownloads>() ||
            dest.hasRoute<RouteProfile>()
    } ?: true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        topLevelItems.forEach { item ->
                            val selected = when (item.route) {
                                is RouteHome -> currentDestination?.hasRoute<RouteHome>() == true
                                is RouteExplore -> currentDestination?.hasRoute<RouteExplore>() == true
                                is RouteLibrary -> currentDestination?.hasRoute<RouteLibrary>() == true
                                is RouteDownloads -> currentDestination?.hasRoute<RouteDownloads>() == true
                                is RouteProfile -> currentDestination?.hasRoute<RouteProfile>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        topLevelItems.forEach { item ->
                            val selected = when (item.route) {
                                is RouteHome -> currentDestination?.hasRoute<RouteHome>() == true
                                is RouteExplore -> currentDestination?.hasRoute<RouteExplore>() == true
                                is RouteLibrary -> currentDestination?.hasRoute<RouteLibrary>() == true
                                is RouteDownloads -> currentDestination?.hasRoute<RouteDownloads>() == true
                                is RouteProfile -> currentDestination?.hasRoute<RouteProfile>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = RouteHome,
                    ) {
                        composable<RouteHome> {
                            HomeScreen(
                                catalog = viewModel.catalog,
                                levelInfo = levelInfo,
                                subscribedIds = subscribedIds,
                                onSeriesClick = { series ->
                                    navController.navigate(RouteSeriesDetail(series.id))
                                },
                                onPlayFirstEpisode = { series ->
                                    val ep = series.episodes.first()
                                    navController.navigate(RoutePlayer(series.id, ep.id))
                                },
                                onToggleSubscribe = { viewModel.toggleSubscribe(it) },
                                onOpenExplore = {
                                    navController.navigate(RouteExplore) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenProfile = {
                                    navController.navigate(RouteProfile) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                            )
                        }

                        composable<RouteExplore> {
                            ExploreScreen(
                                catalog = viewModel.catalog,
                                subscribedIds = subscribedIds,
                                onSeriesClick = { series ->
                                    navController.navigate(RouteSeriesDetail(series.id))
                                },
                            )
                        }

                        composable<RouteLibrary> {
                            LibraryScreen(
                                subscriptionsState = subscriptionsState,
                                likesState = likesState,
                                watchHistoryState = watchHistoryState,
                                onSeriesClick = { series ->
                                    navController.navigate(RouteSeriesDetail(series.id))
                                },
                                onPlayEpisode = { seriesId, episodeId ->
                                    navController.navigate(RoutePlayer(seriesId, episodeId))
                                },
                                onToggleNotify = { seriesId, notify ->
                                    viewModel.toggleNotify(seriesId, notify)
                                },
                            )
                        }

                        composable<RouteDownloads> {
                            DownloadsScreen(
                                downloads = downloads,
                                onPlayOffline = { seriesId, episodeId ->
                                    navController.navigate(RoutePlayer(seriesId, episodeId))
                                },
                                onDeleteOrCancel = { key ->
                                    viewModel.deleteOrCancelDownload(key)
                                },
                            )
                        }

                        composable<RouteProfile> {
                            val completedDownloads = downloads.count {
                                it.status == DownloadStatus.COMPLETED.name
                            }
                            ProfileScreen(
                                profileState = profileState,
                                levelInfo = levelInfo,
                                offlineDownloadCount = completedDownloads,
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                },
                            )
                        }

                        composable<RouteSeriesDetail> { backStackEntry ->
                            val args = backStackEntry.toRoute<RouteSeriesDetail>()
                            val series = CatalogRepository.findSeries(args.seriesId)
                            if (series != null) {
                                SeriesDetailScreen(
                                    series = series,
                                    currentUserId = currentUserId,
                                    isLiked = series.id in likedIds,
                                    isSubscribed = series.id in subscribedIds,
                                    downloads = downloads,
                                    watchHistory = historyList,
                                    commentsState = commentsState,
                                    onActivateComments = { viewModel.selectSeriesForComments(it) },
                                    onBack = { navController.popBackStack() },
                                    onPlayEpisode = { ep ->
                                        navController.navigate(RoutePlayer(series.id, ep.id))
                                    },
                                    onToggleLike = { viewModel.toggleLike(series) },
                                    onToggleSubscribe = { viewModel.toggleSubscribe(series) },
                                    onDownloadEpisode = { ep ->
                                        viewModel.downloadEpisode(series, ep)
                                    },
                                    onDeleteOrCancelDownload = { key ->
                                        viewModel.deleteOrCancelDownload(key)
                                    },
                                    onPostComment = { text ->
                                        viewModel.postComment(series.id, null, text)
                                    },
                                    onDeleteComment = { commentId ->
                                        viewModel.deleteComment(series.id, commentId)
                                    },
                                )
                            }
                        }

                        composable<RoutePlayer> { backStackEntry ->
                            val args = backStackEntry.toRoute<RoutePlayer>()
                            val series = CatalogRepository.findSeries(args.seriesId)
                            val initialEpisode = CatalogRepository.findEpisode(args.seriesId, args.episodeId)
                            if (series != null && initialEpisode != null) {
                                var activeEpisode by remember(args.episodeId) {
                                    mutableStateOf(initialEpisode)
                                }
                                val epKey = "${series.id}_${activeEpisode.id}"
                                val downloadEntity = downloads.firstOrNull { it.episodeKey == epKey }
                                val historyRecord = historyList.firstOrNull {
                                    it.seriesId == series.id && it.episodeId == activeEpisode.id
                                }

                                PlayerScreen(
                                    series = series,
                                    episode = activeEpisode,
                                    currentUserId = currentUserId,
                                    isLiked = series.id in likedIds,
                                    isSubscribed = series.id in subscribedIds,
                                    downloadEntity = downloadEntity,
                                    watchHistoryRecord = historyRecord,
                                    commentsState = commentsState,
                                    onActivateComments = { viewModel.selectSeriesForComments(it) },
                                    onSelectEpisode = { nextEp -> activeEpisode = nextEp },
                                    onBack = { navController.popBackStack() },
                                    onToggleLike = { viewModel.toggleLike(series) },
                                    onToggleSubscribe = { viewModel.toggleSubscribe(series) },
                                    onDownloadEpisode = {
                                        viewModel.downloadEpisode(series, activeEpisode)
                                    },
                                    onDeleteOrCancelDownload = {
                                        viewModel.deleteOrCancelDownload(epKey)
                                    },
                                    onSaveWatchProgress = { pos, dur, complete ->
                                        viewModel.saveWatchProgress(series, activeEpisode, pos, dur, complete)
                                    },
                                    onPostComment = { text ->
                                        viewModel.postComment(series.id, activeEpisode.number, text)
                                    },
                                    onDeleteComment = { commentId ->
                                        viewModel.deleteComment(series.id, commentId)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
