package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.TextPrimary

@Composable
fun MaemiTopHeader(
    title: String,
    badgeColor: Color,
    onHistoryClick: () -> Unit,
    onExploreClick: () -> Unit,
    onCommunityClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onHistoryClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("header_history_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = "Histórico",
                    tint = TextPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }

            IconButton(
                onClick = onExploreClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("header_explore_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = "Explorar",
                    tint = TextPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }

            IconButton(
                onClick = onCommunityClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("header_community_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Groups,
                    contentDescription = "Comunidade",
                    tint = TextPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }

            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(40.dp)
                    .clickable(onClick = onProfileClick)
                    .testTag("header_profile_button"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_profile_avatar),
                    contentDescription = "Perfil e Ajustes",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(PanelSurface)
                        .border(1.5.dp, badgeColor.copy(alpha = 0.7f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 1.dp, y = (-1).dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
        }
    }
}
