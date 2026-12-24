package id.laukpauk.ui.orders

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.getSystemService
import androidx.core.graphics.createBitmap
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import id.laukpauk.R
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.common.openUrl
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Dates

/** Something is left to pay and the backend says how. */
private val BuyerTransaction.isPayable: Boolean
    get() = status == BuyerTransaction.STATUS_PENDING && paymentAmount > 0 &&
        (!paymentCode.isNullOrEmpty() || !paymentUrl.isNullOrEmpty())

/**
 * How to pay a pending order, whichever payment gateway it went to: by `payment_type` a code to copy (a virtual account
 * or a store payment code), a QRIS code drawn from `payment_code`, or `payment_url` to open; then the deadline and the
 * gateway's steps (`payment_instructions`). Nothing when nothing is left to pay.
 */
@Composable
fun PaymentPanel(order: BuyerTransaction, onCopy: (String) -> Unit, onOpen: (String) -> Unit) {
    if (!order.isPayable) {
        return
    }
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        val code = order.paymentCode.orEmpty()
        if (code.isNotEmpty() && order.paymentType == BuyerTransaction.PAYMENT_TYPE_QR) {
            Text(stringResource(R.string.payment_scan_qr), style = type.bodySmall, color = colors.onSurfaceVariant)
            remember(code) { qrCode(code, 600) }?.let {
                Image(
                    it.asImageBitmap(), stringResource(R.string.payment_qr_description),
                    Modifier.size(220.dp).background(Color.White).padding(8.dp),
                )
            }
        } else if (code.isNotEmpty() && order.paymentType != BuyerTransaction.PAYMENT_TYPE_REDIRECT) {
            Text(stringResource(R.string.payment_code), style = type.bodySmall, color = colors.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SelectionContainer { Text(code, style = type.titleLarge, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                SecondaryButton(stringResource(R.string.payment_copy), { onCopy(code) })
            }
        }
        val url = order.paymentUrl.orEmpty()
        if (url.isNotEmpty()) {
            PrimaryButton(stringResource(R.string.payment_open), { onOpen(url) })
        }
        val due = Dates.format(order.paymentDueDate, "d MMMM yyyy HH:mm")
        if (due.isNotEmpty()) {
            Text(stringResource(R.string.payment_due, due), style = type.bodySmall, color = colors.error)
        }
        val steps = instructions(order.paymentInstructions)
        if (steps.isNotEmpty()) {
            Text(steps, Modifier.fillMaxWidth().padding(top = 4.dp), style = type.bodySmall)
        }
    }
}

/** The steps, numbered, under their title. */
internal fun instructions(instructions: BuyerTransaction.PaymentInstructions?): String {
    val steps = instructions?.steps.orEmpty()
    if (steps.isEmpty()) {
        return ""
    }
    val title = listOfNotNull(instructions?.title?.ifEmpty { null })
    return (title + steps.mapIndexed { i, step -> "${i + 1}. $step" }).joinToString("\n")
}

/** A QR code of [content], [size] pixels square; null when it can't be encoded. */
internal fun qrCode(content: String, size: Int): Bitmap? {
    val matrix = try {
        QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    } catch (e: WriterException) {
        return null
    } catch (e: IllegalArgumentException) {
        return null
    }
    val pixels = IntArray(size * size) { i ->
        if (matrix[i % size, i / size]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    return createBitmap(size, size, Bitmap.Config.RGB_565).apply { setPixels(pixels, 0, size, 0, 0, size, size) }
}

internal fun Fragment.copyPaymentCode(code: String) {
    val clip = ClipData.newPlainText(getString(R.string.payment_code), code)
    requireContext().getSystemService<ClipboardManager>()?.setPrimaryClip(clip)
    Messages.snack(this, getString(R.string.payment_copied))
}

internal fun Fragment.openPaymentPage(url: String) {
    if (!openUrl(url)) {
        Messages.snack(this, getString(R.string.payment_open_failed))
    }
}

/** [PaymentPanel] in a screen that is still in XML. */
object PaymentPanelView {

    @JvmStatic
    fun bind(fragment: Fragment, container: ViewGroup, order: BuyerTransaction?) {
        container.removeAllViews()
        container.isVisible = order?.isPayable == true
        if (order != null && container.isVisible) {
            container.addView(
                fragment.composeScreen { PaymentPanel(order, fragment::copyPaymentCode, fragment::openPaymentPage) },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PaymentPanelPreview() = LaukpaukTheme {
    val order = previewOrder(BuyerTransaction.STATUS_PENDING).apply { paymentCode = "8808 1234 5678" }
    PaymentPanel(order, {}, {})
}
