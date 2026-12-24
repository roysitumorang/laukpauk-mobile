package id.laukpauk.ui.notification

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.EmptyState
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.OnScrolledToEnd
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Dates

private const val BODY_MAX = 75

/** Notifikasi: [header], "Tandai semua dibaca" while something is unread, and the list with pull-to-refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    state: NotificationUiState,
    onOpen: (BuyerNotification) -> Unit,
    onReadAll: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        header()
        if (state.hasUnread) {
            Text(
                stringResource(R.string.notification_read_all),
                Modifier
                    .align(Alignment.End)
                    .clickable(enabled = !state.isMarkingAllRead, role = Role.Button, onClick = onReadAll)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        PullToRefreshBox(state.isRefreshing, onRefresh, Modifier.weight(1f).fillMaxWidth()) {
            val list = rememberLazyListState()
            OnScrolledToEnd(list, onLoadMore)
            LazyColumn(Modifier.fillMaxSize(), list) {
                items(state.items.orEmpty()) { NotificationRow(it, Modifier.clickable { onOpen(it) }) }
                if (state.items?.isEmpty() == true) {
                    // in the list, so that it can be pulled down too
                    item { EmptyState(stringResource(R.string.notification_empty), Modifier.fillParentMaxSize()) }
                }
            }
            if (state.isLoading && !state.isRefreshing) {
                Loading()
            }
        }
    }
}

/** Picture, subject, the start of the body and the time; a light green row while it is unread. */
@Composable
private fun NotificationRow(notification: BuyerNotification, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.background(if (notification.isRead) colors.surface else colors.primaryContainer).then(modifier)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            val photo = Modifier.size(44.dp)
            if (notification.photo.isNullOrEmpty()) {
                Image(painterResource(R.drawable.laukpauk_icon), null, photo, contentScale = ContentScale.Crop)
            } else {
                NetworkImage(notification.photo, null, photo.clip(CircleShape), small = true)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    notification.subject.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.SemiBold,
                )
                Text(
                    notification.body.orEmpty().let { if (it.length >= BODY_MAX) it.take(BODY_MAX) + ".." else it },
                    Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    Dates.dateTime(notification.createdAt),
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider()
    }
}

internal fun previewNotification(id: String, read: Boolean) = BuyerNotification().apply {
    this.id = id
    subject = "Pesanan sedang dikirim"
    body = "Pesanan LP-2612-0001 sedang dalam perjalanan ke alamat Anda. Siapkan uang pas ya, terima kasih!"
    createdAt = "2026-12-24T10:01:00+07:00"
    readAt = createdAt.takeIf { read }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun NotificationScreenPreview() = LaukpaukTheme {
    NotificationScreen(
        NotificationUiState(listOf(previewNotification("1", false), previewNotification("2", true)), isLoading = false),
        {}, {}, {}, {},
    ) { BuyerHeader("Jl. Kebon Jeruk Raya No. 27", 3, 1, {}, {}, {}, {}) }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun NotificationScreenEmptyPreview() = LaukpaukTheme {
    Box { NotificationScreen(NotificationUiState(emptyList(), isLoading = false), {}, {}, {}, {}) {} }
}
