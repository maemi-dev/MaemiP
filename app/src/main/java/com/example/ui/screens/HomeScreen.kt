package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MusicaEntity
import com.example.data.local.PlaylistComMusicas
import com.example.player.PlaybackUiState
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.MaemiAccentGradient
import com.example.ui.theme.MaemiGlassBorderGradient
import com.example.ui.theme.MagentaPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.SoftPink
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    recentes: List<MusicaEntity>,
    favoritas: List<MusicaEntity>,
    biblioteca: List<MusicaEntity>,
    playlists: List<PlaylistComMusicas>,
    playbackState: PlaybackUiState,
    downloadingIds: Map<String, Float>,
    bottomPadding: PaddingValues,
    onPlayTrack: (MusicaEntity, List<MusicaEntity>) -> Unit,
    onToggleFavorite: (MusicaEntity) -> Unit,
    onAddToPlaylist: (MusicaEntity) -> Unit,
    onDownloadTrack: (MusicaEntity) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToLibraryTab: (Int) -> Unit
) {
    val moodSuggestions = listOf(
        "Synthwave Night",
        "Lo-Fi Chill",
        "Treino Phonk",
        "MPB Acústico",
        "Deep House",
        "Rock Clássico"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Maemi-P",
                        style = MaterialTheme.typography.displaySmall.copy(
                            brush = MaemiAccentGradient
                        )
                    )
                    Text(
                        text = "Áudio sem limites • Local & Online",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = { onNavigateToSearch(null) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PanelSurface)
                        .border(1.dp, MaemiGlassBorderGradient, CircleShape)
                        .testTag("home_search_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Buscar músicas",
                        tint = TextPrimary
                    )
                }
            }
        }

        // Hero Card
        item {
            val mixPool = (recentes + favoritas + biblioteca).distinctBy { it.id }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaemiGlassBorderGradient, RoundedCornerShape(24.dp))
                    .clickable {
                        if (mixPool.isNotEmpty()) {
                            onPlayTrack(mixPool.first(), mixPool)
                        } else {
                            onNavigateToSearch("Synthwave")
                        }
                    }
                    .testTag("home_hero_card")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_home_hero_banner),
                    contentDescription = "Banner Maemi-P",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.88f),
                                    ObsidianBlack.copy(alpha = 0.45f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonPurple.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (mixPool.isNotEmpty()) "SEU MIX MAEMI" else "DESCOBERTA ONLINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftPink
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (mixPool.isNotEmpty()) "Continuar Vibrando" else "Explore o Som",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (mixPool.isNotEmpty()) {
                                    "${mixPool.size} faixas prontas na sua coleção"
                                } else {
                                    "Busque no YouTube ou importe seus .mp3"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaemiAccentGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Tocar mix",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickStatCard(
                    title = "Playlists",
                    count = playlists.size,
                    icon = Icons.Rounded.QueueMusic,
                    accent = NeonPurple,
                    onClick = { onNavigateToLibraryTab(0) },
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    title = "Curtidas",
                    count = favoritas.size,
                    icon = Icons.Rounded.Favorite,
                    accent = MagentaPink,
                    onClick = { onNavigateToLibraryTab(1) },
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    title = "Biblioteca",
                    count = biblioteca.size,
                    icon = Icons.Rounded.Folder,
                    accent = SoftViolet,
                    onClick = { onNavigateToLibraryTab(2) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Mood / Discovery Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = null,
                        tint = MagentaPink,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Estações & Recomendações",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(moodSuggestions) { mood ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(PanelSurface)
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            NeonPurple.copy(alpha = 0.45f),
                                            MagentaPink.copy(alpha = 0.35f)
                                        )
                                    ),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { onNavigateToSearch(mood) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("home_mood_$mood")
                        ) {
                            Text(
                                text = mood,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Ouvidas Recentemente
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ouvidas Recentemente",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                if (recentes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(PanelSurface)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Suas faixas reproduzidas aparecerão aqui para acesso instantâneo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(recentes, key = { "rec_${it.id}" }) { track ->
                            Column(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onPlayTrack(track, recentes) }
                            ) {
                                AlbumArtwork(
                                    capaUri = track.capaUri,
                                    modifier = Modifier.size(142.dp),
                                    cornerRadius = 18.dp,
                                    glowElevation = 10.dp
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

        // Músicas Curtidas
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Músicas Curtidas",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (favoritas.isNotEmpty()) {
                    Text(
                        text = "Ver todas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MagentaPink,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigateToLibraryTab(1) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (favoritas.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(PanelSurface)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Toque no coração ❤️ em qualquer música para salvá-la nos seus favoritos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(favoritas.take(6), key = { "fav_home_${it.id}" }) { track ->
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    TrackRowItem(
                        musica = track,
                        isCurrent = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        downloadProgress = downloadingIds[track.id],
                        onPlayClick = { onPlayTrack(track, favoritas) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onDownloadClick = { onDownloadTrack(track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStatCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(PanelSurface)
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}
