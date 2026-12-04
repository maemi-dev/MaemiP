package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MusicaEntity
import com.example.data.local.OrigemMusica
import com.example.ui.theme.MagentaPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TrackRowItem(
    musica: MusicaEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    downloadProgress: Float? = null,
    onPlayClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    extraActionLabel: String? = null,
    onExtraActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val containerColor = if (isCurrent) {
        PanelElevated.copy(alpha = 0.92f)
    } else {
        PanelSurface.copy(alpha = 0.68f)
    }
    val borderColor = if (isCurrent) {
        NeonPurple.copy(alpha = 0.55f)
    } else {
        Color.White.copy(alpha = 0.06f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onPlayClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("track_row_${musica.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            AlbumArtwork(
                capaUri = musica.capaUri,
                modifier = Modifier.size(54.dp),
                cornerRadius = 12.dp,
                glowElevation = if (isCurrent) 10.dp else 4.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (isPlaying) MagentaPink else SoftViolet,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = musica.titulo,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isCurrent) SoftViolet else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SourceChip(musica = musica)
                Text(
                    text = "${musica.artista} • ${formatDurationMs(musica.duracaoMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (downloadProgress != null) {
            CircularProgressIndicator(
                progress = { downloadProgress },
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(22.dp),
                color = MagentaPink,
                strokeWidth = 2.5.dp
            )
        } else if (musica.caminhoDownload != null) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Disponível offline",
                tint = SuccessMint,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(18.dp)
            )
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("favorite_button_${musica.id}")
        ) {
            Icon(
                imageVector = if (musica.isFavorita) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_favorite),
                tint = if (musica.isFavorita) MagentaPink else TextMuted
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("more_options_${musica.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Mais opções",
                    tint = TextSecondary
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(PanelElevated)
            ) {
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
                if (onDownloadClick != null && musica.videoId != null && musica.caminhoDownload == null) {
                    DropdownMenuItem(
                        text = { Text("Baixar para ouvir offline", color = TextPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MagentaPink
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDownloadClick()
                        }
                    )
                }
                if (extraActionLabel != null && onExtraActionClick != null) {
                    DropdownMenuItem(
                        text = { Text(extraActionLabel, color = TextPrimary) },
                        onClick = {
                            menuExpanded = false
                            onExtraActionClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceChip(musica: MusicaEntity) {
    val (label, color) = when {
        musica.caminhoDownload != null || musica.origem == OrigemMusica.DOWNLOADED -> "Offline" to SuccessMint
        musica.origem == OrigemMusica.LOCAL -> "Local" to SoftViolet
        else -> "Online" to MagentaPink
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
