package id.laukpauk.ui.orders

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.getSystemService
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.repository.TransactionRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.EmptyState
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.util.ServerPath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * An order's invoice (`GET buyer/transactions/:id/invoice`, an HTML page the request needs the session's token for, so
 * it is fetched here and shown in a WebView). "Cetak" and the page's own button print it or save it as PDF.
 * Arguments: `transactionId`, and `referenceNumber` (the title and the PDF's name).
 */
class InvoiceFragment : Fragment() {

    private val viewModel: InvoiceViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val id = requireArguments().getString("transactionId", "")
        ViewModelFactory.of { InvoiceViewModel(c.transactionRepository, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val number = requireArguments().getString("referenceNumber", "")
        return composeScreen {
            val page by viewModel.page.collectAsStateWithLifecycle()
            InvoiceScreen(
                number.ifEmpty { stringResource(R.string.orders_invoice) },
                page,
                onPrint = { print(it, "Invoice $number".trim()) },
                onBack = { findNavController().navigateUp() },
            )
        }
    }

    private fun print(page: WebView, name: String) {
        val a4 = PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
        // the activity's: it starts the print dialog
        requireActivity().getSystemService<PrintManager>()?.print(name, page.createPrintDocumentAdapter(name), a4)
    }
}

class InvoiceViewModel(repository: TransactionRepository, transactionId: String) : ViewModel() {

    private val _page = MutableStateFlow(Resource.loading<String>())

    /** The page's HTML. */
    val page: StateFlow<Resource<String>> = _page.asStateFlow()

    init {
        repository.invoice(transactionId) { _page.value = it }
    }
}

/** [onPrint] gets the shown page. */
@Composable
private fun InvoiceScreen(title: String, page: Resource<String>, onPrint: (WebView) -> Unit, onBack: () -> Unit) {
    var shown by remember { mutableStateOf<WebView?>(null) }
    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack) {
            TextButton({ shown?.let(onPrint) }, enabled = shown != null) {
                Text(stringResource(R.string.orders_invoice_print))
            }
        }
        Box(Modifier.weight(1f)) {
            val html = page.data
            if (page.isSuccess && !html.isNullOrEmpty()) {
                AndroidView(
                    { invoiceView(it, html, onFinished = { view -> shown = view }, onPrint) },
                    Modifier.fillMaxSize().alpha(if (shown == null) 0f else 1f),
                    onRelease = {
                        it.removeJavascriptInterface(PrintBridge.NAME)
                        it.destroy()
                    },
                )
            } else if (!page.isLoading) {
                EmptyState(stringResource(R.string.orders_invoice_failed))
            }
            if (page.isLoading || (page.isSuccess && !html.isNullOrEmpty() && shown == null)) {
                Loading()
            }
        }
    }
}

/** JavaScript is on only for the page's "Cetak / simpan PDF" button: `window.print()` does nothing in a WebView. */
@SuppressLint("SetJavaScriptEnabled")
private fun invoiceView(context: Context, html: String, onFinished: (WebView) -> Unit, onPrint: (WebView) -> Unit) =
    WebView(context).apply {
        settings.javaScriptEnabled = true
        addJavascriptInterface(PrintBridge { post { onPrint(this) } }, PrintBridge.NAME)
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                view.evaluateJavascript("window.print = function () { ${PrintBridge.NAME}.print(); };", null)
                onFinished(view)
            }
        }
        loadDataWithBaseURL(ServerPath.baseURL(), html, "text/html", "utf-8", null)
    }

/** `LaukPauk.print()` from the page; not on the main thread. */
private class PrintBridge(private val onPrint: () -> Unit) {

    @JavascriptInterface
    fun print() = onPrint()

    companion object {
        const val NAME = "LaukPauk"
    }
}
