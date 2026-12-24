package id.laukpauk.ui.notification

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Dates

/** One notification: picture (or the logo), subject, body and time. */
@Composable
fun NotificationDetailScreen(notification: Resource<BuyerNotification>, onBack: () -> Unit) {
    val loaded = notification.data.takeIf { notification.isSuccess }
    Column(Modifier.fillMaxSize()) {
        TopBar(loaded?.subject.orEmpty(), onBack)
        when {
            notification.isLoading -> Loading()
            loaded == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.notification_not_registered),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> Content(loaded)
        }
    }
}

@Composable
private fun Content(notification: BuyerNotification) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.verticalScroll(rememberScrollState())) {
        val photo = Modifier.fillMaxWidth().height(240.dp)
        if (notification.photo.isNullOrEmpty()) {
            Image(painterResource(R.drawable.laukpauk_icon), null, photo, contentScale = ContentScale.None)
        } else {
            NetworkImage(notification.photo, null, photo)
        }
        Column(Modifier.padding(15.dp), Arrangement.spacedBy(15.dp)) {
            Text(
                notification.subject.orEmpty(),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(notification.body.orEmpty(), style = MaterialTheme.typography.bodySmall, color = muted)
            Text(
                stringResource(R.string.notification_at, Dates.dateTime(notification.createdAt)),
                style = MaterialTheme.typography.labelSmall,
                color = muted,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun NotificationDetailScreenPreview() = LaukpaukTheme {
    NotificationDetailScreen(Resource.success(previewNotification("1", true)), {})
}
