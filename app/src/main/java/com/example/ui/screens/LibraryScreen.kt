package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.ErrorCrimson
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

@Composable
fun LibraryScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    playlists: List<PlaylistComMusicas>,
    favoritas: List<MusicaEntity>,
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
    onInstallAllLocal: (List<MusicaEntity>) -> Unit
) {
    var openedPlaylistId by remember { mutableStateOf<Long?>(null) }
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
        if (uri != null) {
            onImportAudioUri(uri)
        }
    }

    LaunchedEffect(selectedTab, hasAudioPermission) {
        if (selectedTab == 2 && hasAudioPermission && locais.isEmpty()) {
            onScanLocal()
        }
    }

    val tabs = listOf("Playlists", "Curtidas", "Locais")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Sua Biblioteca",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${biblioteca.size} faixas salvas • ${playlists.size} playlists",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            if (selectedTab == 0) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaemiAccentGradient)
                        .clickable(onClick = onCreatePlaylistClick)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("create_playlist_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Nova",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PanelSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val selected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MaemiAccentGradient
                            else androidx.compose.ui.graphics.SolidColor(Color.Transparent)
                        )
                        .clickable { onSelectTab(index) }
                        .padding(vertical = 10.dp)
                        .testTag("library_tab_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (selectedTab) {
            0 -> PlaylistsTabContent(
                playlists = playlists,
                biblioteca = biblioteca,
                bottomPadding = bottomPadding,
                onOpenPlaylist = { openedPlaylistId = it },
                onPlayPlaylist = { pl ->
                    if (pl.musicas.isNotEmpty()) onPlayTrack(pl.musicas.first(), pl.musicas)
                },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onAddToPlaylist = onAddToPlaylist,
                playbackState = playbackState,
                downloadingIds = downloadingIds
            )

            1 -> FavoritesTabContent(
                favoritas = favoritas,
                playbackState = playbackState,
                downloadingIds = downloadingIds,
                bottomPadding = bottomPadding,
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onAddToPlaylist = onAddToPlaylist
            )

            2 -> LocalAudioTabContent(
                locais = locais,
                hasPermission = hasAudioPermission,
                isScanning = isScanningLocal,
                playbackState = playbackState,
                bottomPadding = bottomPadding,
                onRequestPermission = { permissionLauncher.launch(audioPermission) },
                onScanLocal = onScanLocal,
                onPickAudioFile = {
                    filePickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/*"))
                },
                onInstallTrack = onInstallLocalTrack,
                onInstallAll = { onInstallAllLocal(locais) },
                onPlayTrack = { track -> onPlayTrack(track, locais) },
                onToggleFavorite = onToggleFavorite,
                onAddToPlaylist = onAddToPlaylist
            )
        }
    }
}

@Composable
private fun PlaylistsTabContent(
    playlists: List<PlaylistComMusicas>,
    biblioteca: List<MusicaEntity>,
    playbackState: PlaybackUiState,
    downloadingIds: Map<String, Float>,
    bottomPadding: PaddingValues,
    onOpenPlaylist: (Long) -> Unit,
    onPlayPlaylist: (PlaylistComMusicas) -> Unit,
    onPlayTrack: (MusicaEntity, List<MusicaEntity>) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(playlists, key = { "pl_${it.playlist.id}" }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PanelSurface)
                    .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(18.dp))
                    .clickable { onOpenPlaylist(item.playlist.id) }
                    .padding(12.dp)
                    .testTag("playlist_card_${item.playlist.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtwork(
                    capaUri = item.playlist.capaUri ?: item.musicas.firstOrNull()?.capaUri,
                    modifier = Modifier.size(60.dp),
                    cornerRadius = 14.dp,
                    glowElevation = 6.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.playlist.nome,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.playlist.descricao.ifBlank { "${item.musicas.size} músicas" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.musicas.size} faixas",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftViolet
                    )
                }
                if (item.musicas.isNotEmpty()) {
                    IconButton(onClick = { onPlayPlaylist(item) }) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Tocar playlist",
                            tint = MagentaPink
                        )
                    }
                }
            }
        }

        if (biblioteca.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Todas na Biblioteca (${biblioteca.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
            items(biblioteca, key = { "lib_${it.id}" }) { track ->
                TrackRowItem(
                    musica = track,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isPlaying = playbackState.isPlaying,
                    downloadProgress = downloadingIds[track.id],
                    onPlayClick = { onPlayTrack(track, biblioteca) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) }
                )
            }
        }
    }
}

@Composable
private fun FavoritesTabContent(
    favoritas: List<MusicaEntity>,
    playbackState: PlaybackUiState,
    downloadingIds: Map<String, Float>,
    bottomPadding: PaddingValues,
    onPlayTrack: (MusicaEntity, List<MusicaEntity>) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit
) {
    if (favoritas.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = MagentaPink,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Nenhuma música curtida ainda",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Toque no ❤️ nas suas faixas favoritas para montar esta coleção.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onPlayTrack(favoritas.first(), favoritas) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tocar Tudo")
                }
                OutlinedButton(
                    onClick = {
                        val shuffled = favoritas.shuffled()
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

        items(favoritas, key = { "fav_tab_${it.id}" }) { track ->
            TrackRowItem(
                musica = track,
                isCurrent = playbackState.currentTrack?.id == track.id,
                isPlaying = playbackState.isPlaying,
                downloadProgress = downloadingIds[track.id],
                onPlayClick = { onPlayTrack(track, favoritas) },
                onToggleFavorite = { onToggleFavorite(track) },
                onAddToPlaylist = { onAddToPlaylist(track) }
            )
        }
    }
}

@Composable
private fun LocalAudioTabContent(
    locais: List<MusicaEntity>,
    hasPermission: Boolean,
    isScanning: Boolean,
    playbackState: PlaybackUiState,
    bottomPadding: PaddingValues,
    onRequestPermission: () -> Unit,
    onScanLocal: () -> Unit,
    onPickAudioFile: () -> Unit,
    onInstallTrack: (MusicaEntity, Boolean) -> Unit,
    onInstallAll: () -> Unit,
    onPlayTrack: (MusicaEntity) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PanelSurface)
                    .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Músicas do Dispositivo (.mp3 / .m4a)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (hasPermission) {
                        "Escaneie os áudios do aparelho e instale-os na sua biblioteca Maemi-P."
                    } else {
                        "Conceda acesso ao áudio para escanear automaticamente ou importe um arquivo diretamente."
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

                val pendentes = locais.count { !it.naBiblioteca }
                if (pendentes > 0) {
                    Button(
                        onClick = onInstallAll,
                        colors = ButtonDefaults.buttonColors(containerColor = MagentaPink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("install_all_local_button")
                    ) {
                        Icon(Icons.Rounded.DownloadDone, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Instalar Todas ($pendentes) na Biblioteca")
                    }
                }
            }
        }

        if (locais.isEmpty() && !isScanning) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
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
                            text = "Nenhum arquivo local listado",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Use Escanear ou Importar para adicionar faixas .mp3 e .m4a.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        items(locais, key = { "loc_${it.id}" }) { track ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TrackRowItem(
                    musica = track,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isPlaying = playbackState.isPlaying,
                    onPlayClick = { onPlayTrack(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    extraActionLabel = if (track.naBiblioteca) "Remover da biblioteca" else "Instalar na biblioteca",
                    onExtraActionClick = { onInstallTrack(track, !track.naBiblioteca) }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    val installed = track.naBiblioteca
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (installed) SuccessMint.copy(alpha = 0.16f) else NeonPurple.copy(alpha = 0.22f)
                            )
                            .clickable { onInstallTrack(track, !installed) }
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
                            text = if (installed) "Instalada na Biblioteca" else "Instalar na Biblioteca",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (installed) SuccessMint else SoftViolet
                        )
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
                        .clip(RoundedCornerShape(20.dp))
                        .background(PanelSurface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtwork(
                        capaUri = playlist.playlist.capaUri ?: playlist.musicas.firstOrNull()?.capaUri,
                        modifier = Modifier.size(80.dp),
                        cornerRadius = 16.dp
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
