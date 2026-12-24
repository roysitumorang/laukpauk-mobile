package id.laukpauk.ui.common

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import id.laukpauk.R
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.ui.theme.LaukpaukTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@get:StringRes
private val WhatsappCode.appName: Int
    get() = if (isTelegram) R.string.messaging_app_telegram else R.string.messaging_app_whatsapp

/**
 * A code for the user to send from the account's WhatsApp or Telegram, as the code's channel says, with a button that
 * opens the app ([sendCode]) and until when it is valid. [note] is the text above it, with the app's name as %1$s.
 */
@Composable
fun CodePanel(
    code: WhatsappCode,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes note: Int = R.string.whatsapp_code_note,
) {
    val app = stringResource(code.appName)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(note, app),
            style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp, textAlign = TextAlign.Center,
        )
        Text(
            if (code.code.length == 6) code.code.take(3) + " " + code.code.drop(3) else code.code,
            Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum", letterSpacing = 0.15.em),
        )
        PrimaryButton(
            stringResource(R.string.whatsapp_code_send, app), onSend, Modifier.padding(top = 16.dp), shape = CircleShape,
        )
        Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            val until = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).format(Date(code.expiresAtMillis))
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Text(
                stringResource(R.string.whatsapp_code_waiting, app, until),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Opens WhatsApp with the message already written, or the store's Telegram bot started with the code; for Telegram that
 * copies the code too, to paste when Telegram drops it from the link.
 */
fun Fragment.sendCode(code: WhatsappCode) {
    val app = getString(code.appName)
    if (code.isTelegram) {
        requireContext().getSystemService<ClipboardManager>()?.let {
            it.setPrimaryClip(ClipData.newPlainText(app, code.code))
            Toast.makeText(requireContext(), R.string.whatsapp_code_copied, Toast.LENGTH_LONG).show()
        }
    }
    try {
        startActivity(Intent(Intent.ACTION_VIEW, code.link.toUri()))
    } catch (e: ActivityNotFoundException) {
        Messages.snack(this, getString(R.string.whatsapp_code_no_app, app))
    }
}

@Preview(showBackground = true)
@Composable
private fun CodePanelPreview() = LaukpaukTheme {
    CodePanel(WhatsappCode("123456", "c", WhatsappCode.CHANNEL_WHATSAPP, "", 0), {})
}
