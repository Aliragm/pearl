package gg.pearl.mobile.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import gg.pearl.mobile.mobile.generated.resources.Res
import gg.pearl.mobile.mobile.generated.resources.gtavi
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

fun defaultGameCover(): DrawableResource = Res.drawable.gtavi

fun gameCoverDescription(gameName: String): String = "Capa de $gameName"

fun normalizeCoverUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return null
    val normalized = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
    return if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
        normalized
    } else {
        null
    }
}

@Composable
fun GameCoverImage(
    coverUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val normalizedUrl = normalizeCoverUrl(coverUrl)
    val fallbackPainter = painterResource(defaultGameCover())

    if (normalizedUrl == null) {
        Image(
            painter = fallbackPainter,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        AsyncImage(
            model = normalizedUrl,
            contentDescription = contentDescription,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}
