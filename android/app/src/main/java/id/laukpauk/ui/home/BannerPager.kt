package id.laukpauk.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.home.ContentItem
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.delay

private const val INTERVAL_MS = 4000L
private const val CAPTION_MAX = 30

/** Shows the next page every 4 seconds, and the first after the last; not while the user drags. */
@Composable
fun AutoAdvance(state: PagerState) {
    val isDragged by state.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(state.settledPage, state.pageCount, isDragged) {
        if (!isDragged && state.pageCount > 1) {
            delay(INTERVAL_MS)
            state.animateScrollToPage((state.settledPage + 1) % state.pageCount)
        }
    }
}

/** A section's banners: rounded pictures with a caption on a white pill. */
@Composable
fun BannerPager(banners: List<ContentItem>, onOpen: (ContentItem) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberPagerState { banners.size }
    AutoAdvance(state)
    HorizontalPager(state, modifier.fillMaxWidth().aspectRatio(16f / 9)) { page ->
        val banner = banners[page]
        Box(Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium).clickable { onOpen(banner) }) {
            NetworkImage(banner.item, null, Modifier.fillMaxSize())
            val caption = banner.remarks.orEmpty()
            Text(
                if (caption.length > CAPTION_MAX) {
                    stringResource(R.string.home_content_long_note, caption.take(CAPTION_MAX))
                } else {
                    caption
                },
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(horizontal = 15.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BannerPagerPreview() = LaukpaukTheme {
    BannerPager(listOf(ContentItem().apply { remarks = "Diskon akhir tahun" }), {})
}
