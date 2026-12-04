package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.MusicaEntity
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.MiniPlayer
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MaemiAccentGradient
import com.example.ui.theme.MaemiTheme
import com.example.ui.theme.MagentaPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.MaemiViewModel

private enum class MaemiTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    SEARCH(R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search, "nav_tab_search"),
    LIBRARY(R.string.nav_library, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_tab_library")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            MaemiTheme {
                MaemiApp()
            }
        }
    }
}

@Composable
fun MaemiApp(viewModel: MaemiViewModel = viewModel()) {
    val context = LocalContext.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val biblioteca by viewModel.biblioteca.collectAsStateWithLifecycle()
    val favoritas by viewModel.favoritas.collectAsStateWithLifecycle()
    val recentes by viewModel.recentes.collectAsStateWithLifecycle()
    val locais by viewModel.locais.collectAsStateWithLifecycle()
    val baixadas by viewModel.baixadas.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val downloadingIds by viewModel.downloadingIds.collectAsStateWithLifecycle()
    val isScanningLocal by viewModel.isScanningLocal.collectAsStateWithLifecycle()
    val selectedHomeCategory by viewModel.selectedHomeCategory.collectAsStateWithLifecycle()
    val homeDiscoveryTracks by viewModel.homeDiscoveryTracks.collectAsStateWithLifecycle()
    val isLoadingDiscovery by viewModel.isLoadingDiscovery.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MaemiTab.HOME) }
    var librarySubTab by rememberSaveable { mutableIntStateOf(0) }
    var showFullPlayer by rememberSaveable { mutableStateOf(false) }
    var showSettingsOverlay by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var trackPendingPlaylist by remember { mutableStateOf<MusicaEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(settings.autoScanLocal) {
        if (settings.autoScanLocal) {
            val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            if (ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED) {
                viewModel.scanLocalAudio()
            }
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        playbackState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearPlaybackError()
        }
    }

    if (showSettingsOverlay && !showFullPlayer) {
        BackHandler { showSettingsOverlay = false }
    } else if (currentTab != MaemiTab.HOME && !showFullPlayer) {
        BackHandler { currentTab = MaemiTab.HOME }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Scaffold(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            containerColor = ObsidianBlack,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = PanelElevated,
                        contentColor = TextPrimary,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    MiniPlayer(
                        playbackState = playbackState,
                        onOpenFullPlayer = { showFullPlayer = true },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onAddToPlaylist = {
                            playbackState.currentTrack?.let { trackPendingPlaylist = it }
                        },
                        onToggleFavorite = {
                            playbackState.currentTrack?.let { viewModel.toggleFavorite(it) }
                        }
                    )

                    MaemiBottomNavigationBar(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            val contentBottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                when (currentTab) {
                    MaemiTab.HOME -> HomeScreen(
                        recentes = recentes,
                        favoritas = favoritas,
                        biblioteca = biblioteca,
                        playlists = playlists,
                        selectedCategory = selectedHomeCategory,
                        discoveryTracks = homeDiscoveryTracks,
                        isLoadingDiscovery = isLoadingDiscovery,
                        playbackState = playbackState,
                        downloadingIds = downloadingIds,
                        bottomPadding = contentBottomPadding,
                        onSelectCategory = viewModel::selectHomeCategory,
                        onPlayTrack = viewModel::playTrack,
                        onPlayCommunityStation = viewModel::playCommunityStation,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onAddToPlaylist = { trackPendingPlaylist = it },
                        onDownloadTrack = viewModel::downloadTrack,
                        onOpenSearch = { currentTab = MaemiTab.SEARCH },
                        onOpenLibraryFavorites = {
                            librarySubTab = 0
                            currentTab = MaemiTab.LIBRARY
                        },
                        onOpenSettings = { showSettingsOverlay = true }
                    )

                    MaemiTab.SEARCH -> SearchScreen(
                        searchState = searchState,
                        playbackState = playbackState,
                        downloadingIds = downloadingIds,
                        bottomPadding = contentBottomPadding,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSearchSubmit = viewModel::searchOnline,
                        onPlayTrack = viewModel::playTrack,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onAddToPlaylist = { trackPendingPlaylist = it },
                        onDownloadTrack = viewModel::downloadTrack
                    )

                    MaemiTab.LIBRARY -> LibraryScreen(
                        selectedTab = librarySubTab,
                        onSelectTab = { librarySubTab = it },
                        playlists = playlists,
                        favoritas = favoritas,
                        baixadas = baixadas,
                        recentes = recentes,
                        locais = locais,
                        biblioteca = biblioteca,
                        playbackState = playbackState,
                        downloadingIds = downloadingIds,
                        isScanningLocal = isScanningLocal,
                        bottomPadding = contentBottomPadding,
                        onPlayTrack = viewModel::playTrack,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onAddToPlaylist = { trackPendingPlaylist = it },
                        onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                        onDeletePlaylist = viewModel::deletePlaylist,
                        onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                        onScanLocal = viewModel::scanLocalAudio,
                        onImportAudioUri = viewModel::importLocalAudioUri,
                        onInstallLocalTrack = viewModel::installLocalTrack,
                        onInstallAllLocal = viewModel::installAllLocalTracks,
                        onOpenSearch = { currentTab = MaemiTab.SEARCH },
                        onOpenSettings = { showSettingsOverlay = true }
                    )
                }
            }
        }

        // Settings Screen Overlay (opened from Profile Avatar)
        AnimatedVisibility(
            visible = showSettingsOverlay,
            enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut()
        ) {
            SettingsScreen(
                settings = settings,
                downloadedCount = baixadas.size,
                downloadsSizeMb = viewModel.getDownloadsSizeMb(),
                bottomPadding = PaddingValues(bottom = 24.dp),
                onToggleHighQuality = viewModel::setHighAudioQuality,
                onToggleAutoScan = viewModel::setAutoScanLocal,
                onScanLocalNow = {
                    showSettingsOverlay = false
                    librarySubTab = 1
                    currentTab = MaemiTab.LIBRARY
                    viewModel.scanLocalAudio()
                },
                onClearCache = viewModel::clearCache,
                onBack = { showSettingsOverlay = false }
            )
        }

        // Full Screen Player Overlay
        AnimatedVisibility(
            visible = showFullPlayer && playbackState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            val activeId = playbackState.currentTrack?.id
            PlayerScreen(
                playbackState = playbackState,
                downloadProgress = activeId?.let { downloadingIds[it] },
                onClose = { showFullPlayer = false },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onSeekTo = viewModel::seekTo,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = viewModel::toggleFavorite,
                onAddToPlaylist = { trackPendingPlaylist = it },
                onDownloadTrack = viewModel::downloadTrack,
                onPlayFromQueue = { track ->
                    viewModel.playTrack(track, playbackState.queue)
                }
            )
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = { nome, desc ->
                viewModel.createPlaylist(nome, desc)
                showCreatePlaylistDialog = false
            }
        )
    }

    trackPendingPlaylist?.let { track ->
        AddToPlaylistDialog(
            musica = track,
            playlists = playlists,
            onDismiss = { trackPendingPlaylist = null },
            onSelectPlaylist = { playlistId, playlistName ->
                viewModel.addTrackToPlaylist(playlistId, playlistName, track)
            },
            onCreateNewClick = { showCreatePlaylistDialog = true }
        )
    }
}

@Composable
private fun MaemiBottomNavigationBar(
    currentTab: MaemiTab,
    onSelectTab: (MaemiTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBlack)
    ) {
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.8.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaemiTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (selected) {
                                    Modifier.shadow(
                                        elevation = 12.dp,
                                        shape = CircleShape,
                                        ambientColor = NeonPurple,
                                        spotColor = MagentaPink
                                    )
                                } else Modifier
                            )
                            .clip(CircleShape)
                            .background(
                                if (selected) MaemiAccentGradient
                                else SolidColor(Color.Transparent)
                            )
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (selected) Color.White else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) Color.White else TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
