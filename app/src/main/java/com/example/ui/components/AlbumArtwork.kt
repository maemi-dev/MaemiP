package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.MagentaPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PanelElevated

@Composable
fun AlbumArtwork(
    capaUri: String?,
    contentDescription: String = stringResource(R.string.cd_album_art),
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    glowElevation: Dp = 8.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val context = LocalContext.current

    Box(
        modifier = modifier
            .shadow(
                elevation = glowElevation,
                shape = shape,
                ambientColor = NeonPurple.copy(alpha = 0.55f),
                spotColor = MagentaPink.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(PanelElevated)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(capaUri?.takeIf { it.isNotBlank() } ?: R.drawable.img_default_album_art)
                .crossfade(true)
                .build(),
            placeholder = painterResource(R.drawable.img_default_album_art),
            error = painterResource(R.drawable.img_default_album_art),
            fallback = painterResource(R.drawable.img_default_album_art),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
