package id.laukpauk.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.R
import id.laukpauk.data.model.gift.Gift
import id.laukpauk.data.repository.GiftRepository
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The home page's gift alert: once per app launch, 3 seconds after the home page shows, the gifts valid now. None when
 * signed out, while gifts are off or when there are none.
 */
class GiftAlertViewModel(private val repository: GiftRepository) : ViewModel() {

    private val _gifts = MutableStateFlow<List<Gift>>(emptyList())

    /** Empty: no alert. */
    val gifts: StateFlow<List<Gift>> = _gifts.asStateFlow()

    init {
        if (!repository.wasAlerted) {
            repository.wasAlerted = true
            viewModelScope.launch {
                delay(DELAY_MS)
                repository.getGifts { _gifts.value = it.data.orEmpty() }
            }
        }
    }

    fun close() {
        _gifts.value = emptyList()
    }

    private companion object {
        const val DELAY_MS = 3000L
    }
}

/** The gifts as pages to swipe, closed with "Tutup". */
@Composable
fun GiftAlert(gifts: List<Gift>, onClose: () -> Unit) {
    AlertDialog(
        onClose,
        { TextButton(onClose) { Text(stringResource(R.string.home_gift_alert_close)) } },
        title = {
            Text(
                if (gifts.size > 1) {
                    stringResource(R.string.home_gift_alert_title_many, gifts.size)
                } else {
                    stringResource(R.string.home_gift_alert_title)
                },
            )
        },
        text = {
            HorizontalPager(rememberPagerState { gifts.size }, Modifier.height(300.dp)) { GiftPage(gifts[it]) }
        },
    )
}

@Composable
private fun GiftPage(gift: Gift) {
    Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (gift.photo.isNullOrEmpty()) {
            Image(painterResource(R.drawable.ic_gift), null, Modifier.size(160.dp))
        } else {
            NetworkImage(gift.photo, null, Modifier.size(160.dp))
        }
        Text(
            gift.name.orEmpty(),
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (!gift.description.isNullOrEmpty()) {
            Text(
                gift.description.orEmpty(), Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
        }
        Text(
            stringResource(R.string.home_gift_alert_minimum, Currency.formatRupiah(gift.minimumPurchase, 0)),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun GiftAlertPreview() = LaukpaukTheme {
    val gift = Gift().apply {
        name = "Tas belanja"
        minimumPurchase = 100000
    }
    GiftAlert(listOf(gift), {})
}
