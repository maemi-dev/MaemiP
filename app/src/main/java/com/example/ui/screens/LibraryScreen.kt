package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.MusicaEntity
import com.example.data.local.PlaylistComMusicas
import com.example.player.PlaybackUiState
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.MaemiTopHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MaemiAccentGradient
import com.example.ui.theme.MaemiGlassBorderGradient
import com.example.ui.theme.MagentaPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class LibrarySortOption(val label: String) {
    ADDED("Quando adicionado"),
    TITLE("Ordem alfabética"),
    RECENT("Ouvidas recentemente")
}

private enum class SmartCollectionType(val title: String) {
    FAVORITAS("Favoritas"),
    BAIXADAS("Baixadas"),
    EM_CACHE("Em cache • Locais"),
    TOP_50("Meu Top 50")
}

@Composable
fun LibraryScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    playlists: List<PlaylistComMusicas>,
    favoritas: List<MusicaEntity>,
    baixadas: List<MusicaEntity>,
    recentes: List<MusicaEntity>,
    locais: List<MusicaEntity>,
    biblioteca: List<MusicaEntity>,
    playbackState: PlaybackUiState,
    downloadingIds: Map<String, Float>,
    isScanningLocal: Boolean,
    bottomPadding: PaddingValues,
    onPlayTrack: (MusicaEntity, List<MusicaEntity>) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onScanLocal: () -> Unit,
    onImportAudioUri: (Uri) -> Unit,
    onInstallLocalTrack: (MusicaEntity, Boolean) -> Unit,
    onInstallAllLocal: (List<MusicaEntity>) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var openedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var openedCollection by rememberSaveable { mutableStateOf<SmartCollectionType?>(null) }
    var sortOption by rememberSaveable { mutableStateOf(LibrarySortOption.ADDED) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(true) }
    var showInlineSearch by rememberSaveable { mutableStateOf(false) }
    var filterQuery by rememberSaveable { mutableStateOf("") }

    val openedPlaylist = playlists.firstOrNull { it.playlist.id == openedPlaylistId }
    if (openedPlaylist != null) {
        BackHandler { openedPlaylistId = null }
        PlaylistDetailView(
            playlist = openedPlaylist,
            playbackState = playbackState,
            downloadingIds = downloadingIds,
            bottomPadding = bottomPadding,
            onBack = { openedPlaylistId = null },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onAddToPlaylist = onAddToPlaylist,
            onRemoveFromPlaylist = { musicaId ->
                onRemoveFromPlaylist(openedPlaylist.playlist.id, musicaId)
            },
            onDeletePlaylist = {
                onDeletePlaylist(openedPlaylist.playlist.id)
                openedPlaylistId = null
            }
        )
        return
    }

    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) onScanLocal()
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportAudioUri(uri)
    }

    val currentCollection = openedCollection
    if (currentCollection != null) {
        BackHandler { openedCollection = null }
        SmartCollectionDetailView(
            collection = currentCollection,
            favoritas = favoritas,
            baixadas = baixadas,
            locais = locais,
            recentes = recentes,
            biblioteca = biblioteca,
            hasAudioPermission = hasAudioPermission,
            isScanning = isScanningLocal,
            playbackState = playbackState,
            downloadingIds = downloadingIds,
            bottomPadding = bottomPadding,
            onBack = { openedCollection = null },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onAddToPlaylist = onAddToPlaylist,
            onRequestPermission = { permissionLauncher.launch(audioPermission) },
            onScanLocal = onScanLocal,
            onPickAudioFile = {
                filePickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/*"))
            },
            onInstallLocalTrack = onInstallLocalTrack,
            onInstallAllLocal = onInstallAllLocal
        )
        return
    }

    LaunchedEffect(selectedTab, hasAudioPermission) {
        if (selectedTab == 1 && hasAudioPermission && locais.isEmpty()) {
            onScanLocal()
        }
    }

    val filterChips = listOf("Playlists", "Músicas", "Álbuns", "Artistas", "Podcasts")

    val allSongsPool = remember(biblioteca, locais, favoritas, baixadas, sortOption, filterQuery) {
        val merged = (biblioteca + locais + favoritas + baixadas).distinctBy { it.id }
        val filtered = if (filterQuery.isBlank()) merged else {
            merged.filter {
                it.titulo.contains(filterQuery, ignoreCase = true) ||
                    it.artista.contains(filterQuery, ignoreCase = true) ||
                    it.album.contains(filterQuery, ignoreCase = true)
            }
        }
        when (sortOption) {
            LibrarySortOption.ADDED -> filtered.sortedByDescending { it.adicionadaEm }
            LibrarySortOption.TITLE -> filtered.sortedBy { it.titulo.lowercase() }
            LibrarySortOption.RECENT -> filtered.sortedByDescending { it.ultimoAcessoEm }
        }
    }

    val filteredPlaylists = remember(playlists, filterQuery, sortOption) {
        val base = if (filterQuery.isBlank()) playlists else {
            playlists.filter { it.playlist.nome.contains(filterQuery, ignoreCase = true) }
        }
        when (sortOption) {
            LibrarySortOption.TITLE -> base.sortedBy { it.playlist.nome.lowercase() }
            else -> base
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Subtle purple glow behind top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NeonPurple.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = bottomPadding.calculateBottomPadding() + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header
            item {
                MaemiTopHeader(
                    title = "Biblioteca",
                    badgeColor = NeonPurple,
                    onHistoryClick = { openedCollection = SmartCollectionType.TOP_50 },
                    onExploreClick = onOpenSearch,
                    onCommunityClick = { onSelectTab(0) },
                    onProfileClick = onOpenSettings
                )
            }

            // 2. Horizontal Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filterChips.indices.toList()) { index ->
                        val title = filterChips[index]
                        val selected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .then(
                                    if (selected) {
                                        Modifier.shadow(
                                            elevation = 10.dp,
                                            shape = CircleShape,
                                            ambientColor = NeonPurple,
                                            spotColor = NeonPurple
                                        )
                                    } else Modifier
                                )
                                .clip(CircleShape)
                                .background(
                                    if (selected) PanelElevated.copy(alpha = 0.92f)
                                    else GlassPanel.copy(alpha = 0.7f)
                                )
                                .border(
                                    width = if (selected) 1.3.dp else 1.dp,
                                    color = if (selected) NeonPurple else Color.White.copy(alpha = 0.12f),
                                    shape = CircleShape
                                )
                                .clickable { onSelectTab(index) }
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                                .testTag("library_chip_$index")
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }

            // 3. Control Bar: Sort Dropdown + Search & Grid/List Toggle
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { sortMenuExpanded = true }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                    .testTag("library_sort_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sortOption.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Ordenar",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                                modifier = Modifier.background(PanelElevated)
                            ) {
                                LibrarySortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                color = if (option == sortOption) SoftViolet else TextPrimary
                                            )
                                        },
                                        onClick = {
                                            sortOption = option
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    showInlineSearch = !showInlineSearch
                                    if (!showInlineSearch) filterQuery = ""
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("library_inline_search_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showInlineSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = "Filtrar biblioteca",
                                    tint = if (showInlineSearch) NeonPurple else TextPrimary
                                )
                            }

                            IconButton(
                                onClick = { isGridView = !isGridView },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("library_view_mode_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isGridView) Icons.Outlined.GridView else Icons.AutoMirrored.Rounded.ViewList,
                                    contentDescription = "Alternar visualização",
                                    tint = TextPrimary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showInlineSearch) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text("Filtrar por nome, artista ou playlist...", color = TextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PanelSurface,
                                unfocusedContainerColor = PanelSurface,
                                focusedBorderColor = NeonPurple,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 4. 2-Column Smart Collection Grid (4 Square Cards)
            if (selectedTab == 0) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SmartGridCard(
                                label = "Favoritas",
                                count = favoritas.size,
                                icon = Icons.Outlined.FavoriteBorder,
                                onClick = { openedCollection = SmartCollectionType.FAVORITAS },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_card_favoritas")
                            )
                            SmartGridCard(
                                label = "Baixadas",
                                count = baixadas.size,
                                icon = Icons.Outlined.CheckCircle,
                                onClick = { openedCollection = SmartCollectionType.BAIXADAS },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_card_baixadas")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SmartGridCard(
                                label = "Em cache",
                                count = locais.size,
                                icon = Icons.Outlined.Cached,
                                onClick = { openedCollection = SmartCollectionType.EM_CACHE },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_card_em_cache")
                            )
                            SmartGridCard(
                                label = "Meu Top 50",
                                count = recentes.size.coerceAtMost(50),
                                icon = Icons.Outlined.BarChart,
                                onClick = { openedCollection = SmartCollectionType.TOP_50 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_card_top50")
                            )
                        }
                    }
                }
            }

            // 5. Tab Content Below
            when (selectedTab) {
                // Playlists
                0 -> {
                    item {
                        Text(
                            text = "Suas Playlists (${filteredPlaylists.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                        )
                    }

                    if (isGridView) {
                        val rows = filteredPlaylists.chunked(2)
                        items(rows) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                pair.forEach { pl ->
                                    PlaylistGridCard(
                                        playlist = pl,
                                        onClick = { openedPlaylistId = pl.playlist.id },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(filteredPlaylists, key = { "pl_list_${it.playlist.id}" }) { item ->
                            PlaylistListCard(
                                playlist = item,
                                onClick = { openedPlaylistId = item.playlist.id },
                                onPlay = {
                                    if (item.musicas.isNotEmpty()) {
                                        onPlayTrack(item.musicas.first(), item.musicas)
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }

                // Músicas (Biblioteca + Scanner Local)
                1 -> {
                    item {
                        LocalScanBannerCard(
                            hasPermission = hasAudioPermission,
                            isScanning = isScanningLocal,
                            locaisCount = locais.size,
                            pendentesCount = locais.count { !it.naBiblioteca },
                            onRequestPermission = { permissionLauncher.launch(audioPermission) },
                            onScanLocal = onScanLocal,
                            onPickAudioFile = {
                                filePickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/*"))
                            },
                            onInstallAll = { onInstallAllLocal(locais) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }

                    if (allSongsPool.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                message = "Nenhuma música listada ainda. Escaneie os arquivos do aparelho ou busque online.",
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    } else {
                        items(allSongsPool, key = { "all_song_${it.id}" }) { track ->
                            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                TrackRowItem(
                                    musica = track,
                                    isCurrent = playbackState.currentTrack?.id == track.id,
                                    isPlaying = playbackState.isPlaying,
                                    downloadProgress = downloadingIds[track.id],
                                    onPlayClick = { onPlayTrack(track, allSongsPool) },
                                    onToggleFavorite = { onToggleFavorite(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) },
                                    extraActionLabel = if (track.naBiblioteca) "Remover da biblioteca" else "Instalar na biblioteca",
                                    onExtraActionClick = { onInstallLocalTrack(track, !track.naBiblioteca) }
                                )
                            }
                        }
                    }
                }

                // Álbuns
                2 -> {
                    val albums = allSongsPool.groupBy { it.album.ifBlank { "Singles & Avulsos" } }
                        .entries.toList()
                    if (albums.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                message = "Seus álbuns locais e salvos aparecerão agrupados aqui.",
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    } else {
                        items(albums, key = { "alb_${it.key}" }) { (albumName, tracks) ->
                            GroupedCollectionRow(
                                title = albumName,
                                subtitle = "${tracks.first().artista} • ${tracks.size} faixas",
                                capaUri = tracks.firstOrNull { !it.capaUri.isNullOrBlank() }?.capaUri,
                                icon = Icons.Rounded.Album,
                                onClick = { onPlayTrack(tracks.first(), tracks) },
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }

                // Artistas
                3 -> {
                    val artists = allSongsPool.groupBy { it.artista.ifBlank { "Artista Desconhecido" } }
                        .entries.toList()
                    if (artists.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                message = "Adicione músicas à biblioteca para navegar por artistas.",
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    } else {
                        items(artists, key = { "art_${it.key}" }) { (artistName, tracks) ->
                            GroupedCollectionRow(
                                title = artistName,
                                subtitle = "${tracks.size} faixas na sua coleção",
                                capaUri = tracks.firstOrNull { !it.capaUri.isNullOrBlank() }?.capaUri,
                                icon = Icons.Rounded.Person,
                                onClick = { onPlayTrack(tracks.first(), tracks) },
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }

                // Podcasts
                4 -> {
                    val podcasts = allSongsPool.filter {
                        it.duracaoMs >= 10 * 60 * 1000L ||
                            it.titulo.contains("podcast", ignoreCase = true)
                    }
                    if (podcasts.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                message = "Nenhum podcast salvo ainda. Busque por podcasts na aba Busca para ouvir ou baixar.",
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    } else {
                        items(podcasts, key = { "pod_${it.id}" }) { track ->
                            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                TrackRowItem(
                                    musica = track,
                                    isCurrent = playbackState.currentTrack?.id == track.id,
                                    isPlaying = playbackState.isPlaying,
                                    downloadProgress = downloadingIds[track.id],
                                    onPlayClick = { onPlayTrack(track, podcasts) },
                                    onToggleFavorite = { onToggleFavorite(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Floating Action Button (+) above Mini-Player
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 20.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 16.dp
                )
                .size(58.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    ambientColor = NeonPurple,
                    spotColor = MagentaPink
                )
                .clip(CircleShape)
                .background(MaemiAccentGradient)
                .clickable(onClick = onCreatePlaylistClick)
                .testTag("create_playlist_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Nova playlist",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun SmartGridCard(
    label: String,
    count: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.18f)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = NeonPurple.copy(alpha = 0.25f),
                    spotColor = NeonPurple.copy(alpha = 0.25f)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            PanelElevated.copy(alpha = 0.85f),
                            PanelSurface.copy(alpha = 0.92f),
                            ObsidianBlack.copy(alpha = 0.95f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            NeonPurple.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.1f),
                            NeonPurple.copy(alpha = 0.35f)
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NeonPurple,
                modifier = Modifier.size(38.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PlaylistGridCard(
    playlist: PlaylistComMusicas,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassPanel)
            .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("playlist_card_${playlist.playlist.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AlbumArtwork(
            capaUri = playlist.playlist.capaUri ?: playlist.musicas.firstOrNull()?.capaUri,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            cornerRadius = 12.dp,
            glowElevation = 6.dp
        )
        Text(
            text = playlist.playlist.nome,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${playlist.musicas.size} faixas",
            style = MaterialTheme.typography.bodyMedium,
            color = SoftViolet,
            maxLines = 1
        )
    }
}

@Composable
private fun PlaylistListCard(
    playlist: PlaylistComMusicas,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassPanel)
            .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("playlist_card_${playlist.playlist.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtwork(
            capaUri = playlist.playlist.capaUri ?: playlist.musicas.firstOrNull()?.capaUri,
            modifier = Modifier.size(58.dp),
            cornerRadius = 12.dp,
            glowElevation = 6.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.playlist.nome,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = playlist.playlist.descricao.ifBlank { "${playlist.musicas.size} músicas" },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (playlist.musicas.isNotEmpty()) {
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Tocar playlist",
                    tint = MagentaPink
                )
            }
        }
    }
}

@Composable
private fun GroupedCollectionRow(
    title: String,
    subtitle: String,
    capaUri: String?,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassPanel)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (capaUri != null) {
            AlbumArtwork(
                capaUri = capaUri,
                modifier = Modifier.size(54.dp),
                cornerRadius = 12.dp,
                glowElevation = 4.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = NeonPurple)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Reproduzir",
            tint = NeonPurple
        )
    }
}

@Composable
private fun LocalScanBannerCard(
    hasPermission: Boolean,
    isScanning: Boolean,
    locaisCount: Int,
    pendentesCount: Int,
    onRequestPermission: () -> Unit,
    onScanLocal: () -> Unit,
    onPickAudioFile: () -> Unit,
    onInstallAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PanelSurface)
            .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Músicas Locais (.mp3 / .m4a)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Text(
            text = if (hasPermission) {
                "$locaisCount faixas encontradas no dispositivo via MediaStore."
            } else {
                "Permita o acesso ao áudio para escanear automaticamente ou importe arquivos avulsos."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { if (hasPermission) onScanLocal() else onRequestPermission() },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                modifier = Modifier
                    .weight(1f)
                    .testTag("scan_local_audio_button")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (hasPermission) "Escanear" else "Permitir")
            }
            OutlinedButton(
                onClick = onPickAudioFile,
                modifier = Modifier
                    .weight(1f)
                    .testTag("import_audio_file_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MagentaPink, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Importar", color = TextPrimary)
            }
        }
        if (pendentesCount > 0) {
            Button(
                onClick = onInstallAll,
                colors = ButtonDefaults.buttonColors(containerColor = MagentaPink),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.DownloadDone, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Instalar Todas ($pendentesCount) na Biblioteca")
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassPanel)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun SmartCollectionDetailView(
    collection: SmartCollectionType,
    favoritas: List<MusicaEntity>,
    baixadas: List<MusicaEntity>,
    locais: List<MusicaEntity>,
    recentes: List<MusicaEntity>,
    biblioteca: List<MusicaEntity>,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    playbackState: PlaybackUiState,
    downloadingIds: Map<String, Float>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (MusicaEntity, List<MusicaEntity>) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit,
    onRequestPermission: () -> Unit,
    onScanLocal: () -> Unit,
    onPickAudioFile: () -> Unit,
    onInstallLocalTrack: (MusicaEntity, Boolean) -> Unit,
    onInstallAllLocal: (List<MusicaEntity>) -> Unit
) {
    val tracks = when (collection) {
        SmartCollectionType.FAVORITAS -> favoritas
        SmartCollectionType.BAIXADAS -> baixadas
        SmartCollectionType.EM_CACHE -> locais
        SmartCollectionType.TOP_50 -> (recentes + favoritas + biblioteca).distinctBy { it.id }.take(50)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("smart_collection_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = TextPrimary
                )
            }
            Text(
                text = collection.title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${tracks.size} faixas",
                style = MaterialTheme.typography.labelLarge,
                color = SoftViolet,
                modifier = Modifier.padding(end = 12.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (collection == SmartCollectionType.EM_CACHE) {
                item {
                    LocalScanBannerCard(
                        hasPermission = hasAudioPermission,
                        isScanning = isScanning,
                        locaisCount = locais.size,
                        pendentesCount = locais.count { !it.naBiblioteca },
                        onRequestPermission = onRequestPermission,
                        onScanLocal = onScanLocal,
                        onPickAudioFile = onPickAudioFile,
                        onInstallAll = { onInstallAllLocal(locais) }
                    )
                }
            }

            if (tracks.isNotEmpty()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onPlayTrack(tracks.first(), tracks) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tocar Tudo")
                        }
                        OutlinedButton(
                            onClick = {
                                val shuffled = tracks.shuffled()
                                onPlayTrack(shuffled.first(), shuffled)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MagentaPink)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aleatório", color = TextPrimary)
                        }
                    }
                }

                items(tracks, key = { "col_${collection.name}_${it.id}" }) { track ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TrackRowItem(
                            musica = track,
                            isCurrent = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            downloadProgress = downloadingIds[track.id],
                            onPlayClick = { onPlayTrack(track, tracks) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            extraActionLabel = if (collection == SmartCollectionType.EM_CACHE) {
                                if (track.naBiblioteca) "Remover da biblioteca" else "Instalar na biblioteca"
                            } else null,
                            onExtraActionClick = if (collection == SmartCollectionType.EM_CACHE) {
                                { onInstallLocalTrack(track, !track.naBiblioteca) }
                            } else null
                        )

                        if (collection == SmartCollectionType.EM_CACHE) {
                            val installed = track.naBiblioteca
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (installed) SuccessMint.copy(alpha = 0.16f)
                                            else NeonPurple.copy(alpha = 0.22f)
                                        )
                                        .clickable { onInstallLocalTrack(track, !installed) }
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (installed) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = if (installed) SuccessMint else SoftViolet,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (installed) "Na Biblioteca" else "Instalar na Biblioteca",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (installed) SuccessMint else SoftViolet
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = SoftViolet,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Nenhuma faixa nesta coleção",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: PlaylistComMusicas,
    playbackState: PlaybackUiState,
    downloadingIds: Map<String, Float>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (MusicaEntity, List<MusicaEntity>) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit,
    onRemoveFromPlaylist: (String) -> Unit,
    onDeletePlaylist: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_detail_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = TextPrimary
                )
            }
            Text(
                text = playlist.playlist.nome,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDeletePlaylist, modifier = Modifier.testTag("delete_playlist_button")) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Excluir playlist",
                    tint = ErrorCrimson
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(PanelSurface)
                        .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtwork(
                        capaUri = playlist.playlist.capaUri ?: playlist.musicas.firstOrNull()?.capaUri,
                        modifier = Modifier.size(80.dp),
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = playlist.playlist.nome,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        if (playlist.playlist.descricao.isNotBlank()) {
                            Text(
                                text = playlist.playlist.descricao,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = "${playlist.musicas.size} faixas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MagentaPink
                        )
                    }
                }
            }

            if (playlist.musicas.isNotEmpty()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onPlayTrack(playlist.musicas.first(), playlist.musicas) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tocar")
                        }
                        OutlinedButton(
                            onClick = {
                                val shuffled = playlist.musicas.shuffled()
                                onPlayTrack(shuffled.first(), shuffled)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MagentaPink)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aleatório", color = TextPrimary)
                        }
                    }
                }

                items(playlist.musicas, key = { "pl_trk_${it.id}" }) { track ->
                    TrackRowItem(
                        musica = track,
                        isCurrent = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        downloadProgress = downloadingIds[track.id],
                        onPlayClick = { onPlayTrack(track, playlist.musicas) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        extraActionLabel = "Remover desta playlist",
                        onExtraActionClick = { onRemoveFromPlaylist(track.id) }
                    )
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = SoftViolet,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Playlist vazia",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Use o menu ⋮ em qualquer música para adicioná-la aqui.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
