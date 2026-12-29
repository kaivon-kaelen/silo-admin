package org.siloserver.admin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.siloserver.admin.data.resolveUrl
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloSurfaceHigh

@Composable
fun PosterImage(
    url: String?,
    baseUrl: String,
    modifier: Modifier = Modifier,
    corner: Dp = 10.dp,
    fallbackIcon: ImageVector = Icons.Rounded.Movie,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(SiloSurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = SiloDim,
            modifier = Modifier.size(24.dp),
        )
        val fullUrl = resolveUrl(baseUrl, url)
        if (!fullUrl.isNullOrBlank()) {
            AsyncImage(
                model = fullUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}
