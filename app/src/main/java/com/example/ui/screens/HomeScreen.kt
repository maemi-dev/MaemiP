package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.MusicaEntity
import com.example.data.local.PlaylistComMusicas
import com.example.player.PlaybackUiState
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.MaemiTopHeader
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MaemiAccentGradient
import com.example.ui.theme.MaemiGlassBorderGradient
import com.example.ui.theme.MagentaPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class CommunityPlaylistCard(
    val title: String,
    val creator: String,
    val searchQuery: String,
    val imageUrl: String?,
    val fallbackRes: Int
)

@Composable
fun HomeScreen(
    recentes: List<MusicaEntity>,
    favoritas: List<MusicaEntity>,
    biblioteca: List<MusicaEntity>,
    playlists: List<PlaylistComMusicas>,
    selectedCategory: String,
    discoveryTracks: List<MusicaEntity>,
    isLoadingDiscovery: Boolean,
    playbackState: PlaybackUiState,
    downloadingIds: Map<String, Float>,
    bottomPadding: PaddingValues,
    onSelectCategory: (String) -> Unit,
    onPlayTrack: (MusicaEntity, List<MusicaEntity>) -> Unit,
    onPlayCommunityStation: (String, String) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit,
    onDownloadTrack: (MusicaEntity) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLibraryFavorites: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val categories = listOf("Podcasts", "Relax", "Romance", "Triste", "Festa")

    val communityCards = remember {
        listOf(
            CommunityPlaylistCard(
                title = "2000's",
                creator = "Casa de Rodapé",
                searchQuery = "2000s pop rock hits playlist",
                imageUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=600&q=80",
                fallbackRes = R.drawable.img_home_hero_banner
            ),
            CommunityPlaylistCard(
                title = "Neon Midnight",
                creator = "Maemi Club",
                searchQuery = "synthwave retrowave night mix",
                imageUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=600&q=80",
                fallbackRes = R.drawable.img_default_album_art
            ),
            CommunityPlaylistCard(
                title = "Lo-Fi Estúdio",
                creator = "Coletivo Sul",
                searchQuery = "lofi hip hop study beats",
                imageUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=600&q=80",
                fallbackRes = R.drawable.img_home_hero_banner
            ),
            CommunityPlaylistCard(
                title = "Acústico BR",
                creator = "Radar Indie",
                searchQuery = "mpb acustico indie brasil",
                imageUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=600&q=80",
                fallbackRes = R.drawable.img_default_album_art
            )
        )
    }

    val forgottenFavoritesPool = remember(favoritas, biblioteca, recentes, discoveryTracks) {
        val localPool = (favoritas + recentes + biblioteca).distinctBy { it.id }
        if (localPool.size >= 4) localPool.take(6) else (localPool + discoveryTracks).distinctBy { it.id }.take(6)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Subtle luxury deep-purple ambient top gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NeonPurple.copy(alpha = 0.16f),
                            MagentaPink.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 1. Header
            item {
                MaemiTopHeader(
                    title = "Início",
                    badgeColor = MagentaPink,
                    onHistoryClick = {
                        if (recentes.isNotEmpty()) {
                            onPlayTrack(recentes.first(), recentes)
                        } else {
                            onOpenLibraryFavorites()
                        }
                    },
                    onExploreClick = onOpenSearch,
                    onCommunityClick = {
                        val first = communityCards.first()
                        onPlayCommunityStation(first.title, first.searchQuery)
                    },
                    onProfileClick = onOpenSettings
                )
            }

            // 2. Category Chips Bar
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories) { category ->
                        val isActive = category == selectedCategory
                        val textColor by animateColorAsState(
                            targetValue = if (isActive) Color.White else TextPrimary.copy(alpha = 0.85f),
                            label = "chipTextColor"
                        )

                        Box(
                            modifier = Modifier
                                .then(
                                    if (isActive) {
                                        Modifier.shadow(
                                            elevation = 14.dp,
                                            shape = CircleShape,
                                            ambientColor = NeonPurple,
                                            spotColor = MagentaPink
                                        )
                                    } else Modifier
                                )
                                .clip(CircleShape)
                                .background(
                                    if (isActive) MaemiAccentGradient
                                    else androidx.compose.ui.graphics.SolidColor(GlassPanel)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isActive) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f),
                                    shape = CircleShape
                                )
                                .clickable { onSelectCategory(category) }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .testTag("home_chip_$category")
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge,
                                color = textColor
                            )
                        }
                    }
                }
            }

            // 3. "Favoritos esquecidos" Vertical List
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Favoritos esquecidos",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Vibe: $selectedCategory",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PanelSurface.copy(alpha = 0.7f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable(enabled = forgottenFavoritesPool.isNotEmpty()) {
                                forgottenFavoritesPool.firstOrNull()?.let {
                                    onPlayTrack(it, forgottenFavoritesPool)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("home_play_all_button")
                    ) {
                        Text(
                            text = "Reproduzir tudo",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            if (isLoadingDiscovery && forgottenFavoritesPool.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MagentaPink)
                    }
                }
            } else if (forgottenFavoritesPool.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(GlassPanel)
                            .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenSearch)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Toque aqui para buscar músicas online ou importe seus arquivos na Biblioteca.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(forgottenFavoritesPool, key = { "home_fav_${it.id}" }) { track ->
                    HomeCompactTrackRow(
                        musica = track,
                        isCurrent = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        downloadProgress = downloadingIds[track.id],
                        onPlayClick = { onPlayTrack(track, forgottenFavoritesPool) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            // 4. "Playlists da comunidade em alta" Horizontal Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Playlists da comunidade em alta",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(communityCards, key = { it.title }) { card ->
                            CommunityCardItem(
                                card = card,
                                onClick = { onPlayCommunityStation(card.title, card.searchQuery) }
                            )
                        }
                    }
                }
            }

            // User Playlists & Recent History Shortcut
            if (recentes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Ouvidas recentemente",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(recentes.take(10), key = { "home_rec_${it.id}" }) { track ->
                                Column(
                                    modifier = Modifier
                                        .width(134.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onPlayTrack(track, recentes) }
                                ) {
                                    AlbumArtwork(
                                        capaUri = track.capaUri,
                                        modifier = Modifier.size(134.dp),
                                        cornerRadius = 16.dp,
                                        glowElevation = 8.dp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = track.titulo,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artista,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (playlists.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Suas playlists",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${playlists.size} coleções",
                            style = MaterialTheme.typography.labelLarge,
                            color = SoftViolet
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCompactTrackRow(
    musica: MusicaEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    downloadProgress: Float?,
    onPlayClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isCurrent) PanelElevated.copy(alpha = 0.85f) else GlassPanel.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = if (isCurrent) NeonPurple.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onPlayClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("home_track_${musica.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtwork(
            capaUri = musica.capaUri,
            modifier = Modifier.size(52.dp),
            cornerRadius = 12.dp,
            glowElevation = if (isCurrent) 10.dp else 4.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = musica.titulo,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = musica.artista,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isCurrent) {
            IconButton(onClick = onPlayClick, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                    contentDescription = "Tocando agora",
                    tint = NeonPurple,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else if (downloadProgress != null) {
            CircularProgressIndicator(
                progress = { downloadProgress },
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .size(20.dp),
                color = MagentaPink,
                strokeWidth = 2.dp
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opções da música",
                    tint = TextSecondary
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(PanelElevated)
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (musica.isFavorita) "Remover dos favoritos" else "Curtir música",
                            color = TextPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (musica.isFavorita) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = MagentaPink
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Adicionar à playlist", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = SoftViolet
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToPlaylist()
                    }
                )
                if (musica.videoId != null && musica.caminhoDownload == null) {
                    DropdownMenuItem(
                        text = { Text("Baixar offline", color = TextPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = NeonPurple
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDownloadClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityCardItem(
    card: CommunityPlaylistCard,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .size(168.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = NeonPurple.copy(alpha = 0.35f),
                spotColor = MagentaPink.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(PanelSurface)
            .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("community_card_${card.title}")
    ) {
        if (card.imageUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(card.imageUrl)
                    .crossfade(true)
                    .build(),
                placeholder = painterResource(card.fallbackRes),
                error = painterResource(card.fallbackRes),
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(card.fallbackRes),
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom dark gradient scrim to highlight overlay text
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ObsidianBlack.copy(alpha = 0.35f),
                            ObsidianBlack.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = card.creator,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
