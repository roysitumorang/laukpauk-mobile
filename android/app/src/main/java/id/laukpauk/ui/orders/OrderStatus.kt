package id.laukpauk.ui.orders

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.ui.theme.LaukpaukTheme

private val STATUS_LABELS = listOf(
    R.string.orders_status_0, R.string.orders_status_1, R.string.orders_status_2, R.string.orders_status_3,
    R.string.orders_status_4, R.string.orders_status_5, R.string.orders_status_6, R.string.orders_status_7,
    R.string.orders_status_8,
)

/** The label of a `buyer/transactions` status or sub-status (0..8; "" for an unknown one). */
@Composable
internal fun statusLabel(status: Int): String = STATUS_LABELS.getOrNull(status)?.let { stringResource(it) }.orEmpty()

/** "Pesanan Diterima" is offered while the order is shipped and the buyer hasn't confirmed it yet. */
internal val BuyerTransaction.canConfirmReceived: Boolean
    get() = status == BuyerTransaction.STATUS_SHIPPED && subStatus == BuyerTransaction.STATUS_SHIPPED

/** How many steps of [OrderSteps] a status has reached: none before payment or when cancelled. */
internal fun stepsReached(status: Int): Int = when (status) {
    BuyerTransaction.STATUS_PAID -> 1
    BuyerTransaction.STATUS_PROCESSED -> 2
    BuyerTransaction.STATUS_SHIPPED -> 3
    BuyerTransaction.STATUS_COMPLETED -> 4
    else -> 0
}

private enum class Step(@DrawableRes val icon: Int, @StringRes val label: Int) {
    RECEIVED(R.drawable.ic_fa_check_circle_regular, R.string.orders_step_received),
    PROCESS(R.drawable.ic_fa_box_open, R.string.orders_step_process),
    SEND(R.drawable.ic_fa_shipping_fast, R.string.orders_step_send),
    DONE(R.drawable.ic_fa_people_carry, R.string.orders_step_done),
}

/** The 4-step delivery indicator (Diterima, Proses, Kirim, Selesai); the status is also written beside it. */
@Composable
internal fun OrderSteps(status: Int, modifier: Modifier = Modifier, size: Dp = 39.dp, showsLabels: Boolean = false) {
    val reached = stepsReached(status)
    val green = MaterialTheme.colorScheme.primary
    val muted = colorResource(R.color.text_muted)
    Row(modifier) {
        for (step in Step.entries) {
            val number = step.ordinal + 1
            Column(horizontalAlignment = Alignment.Start) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(size).background(if (number <= reached) green else muted, CircleShape), Alignment.Center) {
                        Icon(
                            painterResource(step.icon), null, Modifier.size(16.dp), MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    if (step != Step.DONE) {
                        Box(Modifier.size(size / 3, 3.dp).background(if (number < reached) green else muted))
                    }
                }
                if (showsLabels) {
                    Text(
                        stringResource(step.label),
                        Modifier.padding(top = 2.dp).width(size).wrapContentWidth(unbounded = true),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderStepsPreview() = LaukpaukTheme { OrderSteps(BuyerTransaction.STATUS_PROCESSED, showsLabels = true) }
