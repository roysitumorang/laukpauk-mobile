package id.laukpauk.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import id.laukpauk.R

/**
 * A server image, with the "no image" picture while it loads and when it can't be loaded. Clip it with
 * `Modifier.clip(CircleShape)` for a round one.
 *
 * [small] loads the photo's small copy (400 px wide, made by the backend at upload), for lists and tiles, and the photo
 * itself when there is none (photos stored before small copies existed).
 */
@Composable
fun NetworkImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var noSmallCopy by remember(url) { mutableStateOf(false) }
    val noImage = painterResource(R.drawable.no_image)
    AsyncImage(
        model = if (small && !noSmallCopy) Images.smallCopy(url) else url,
        contentDescription = contentDescription,
        modifier = modifier,
        placeholder = noImage,
        error = noImage,
        fallback = noImage,
        onError = { if (small) noSmallCopy = true },
        contentScale = contentScale,
    )
}

/** A bundled image of `assets/img`, e.g. `AssetImage("notifications/order.png", null)`. */
@Composable
fun AssetImage(
    pathInAssetsImg: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    AsyncImage("file:///android_asset/img/$pathInAssetsImg", contentDescription, modifier, contentScale = contentScale)
}
