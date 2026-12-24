package id.laukpauk.ui.account

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.setting.BuyerSetting
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.EmptyState
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.common.openUrl
import id.laukpauk.ui.theme.LaukpaukTheme

/** Chat with Laukpauk on WhatsApp or Telegram. */
class ContactUsFragment : Fragment() {

    private val viewModel: ContactUsViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { ContactUsViewModel(c.settingRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.setting.state.collectAsStateWithLifecycle()
            ContactUsScreen(
                state.isLoading, state.data?.contact(), ::openUrlOrTell, onBack = { findNavController().navigateUp() },
            )
        }
}

/** Opens [url], or says that it can't be. */
internal fun Fragment.openUrlOrTell(url: String) {
    if (!openUrl(url)) {
        val message = getString(R.string.account_url_failed_message, url)
        Messages.info(this, getString(R.string.account_url_failed_title), message, null)
    }
}

@Composable
private fun ContactUsScreen(
    isLoading: Boolean,
    contact: BuyerSetting.Contact?,
    onChat: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.account_contact_title), onBack)
        when {
            isLoading -> Loading()
            contact == null -> EmptyState(stringResource(R.string.account_contact_failed))
            else -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                AssetImage("contact-us.png", null, Modifier.width(112.dp), ContentScale.FillWidth)
                Text(
                    stringResource(R.string.account_contact_help),
                    Modifier.padding(top = 5.dp, bottom = 25.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                val app = if (contact.telegram) R.string.messaging_app_telegram else R.string.messaging_app_whatsapp
                SecondaryButton(
                    stringResource(R.string.account_contact_chat, stringResource(app)), { onChat(contact.url) },
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun ContactUsScreenPreview() = LaukpaukTheme {
    ContactUsScreen(false, BuyerSetting.Contact(false, ""), {}, {})
}
