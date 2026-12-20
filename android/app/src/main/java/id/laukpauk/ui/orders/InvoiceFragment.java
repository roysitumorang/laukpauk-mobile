package id.laukpauk.ui.orders;

import android.content.Context;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import id.laukpauk.R;
import id.laukpauk.databinding.FragmentInvoiceBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.ui.common.AppBars;
import id.laukpauk.util.ServerPath;

/**
 * An order's invoice ({@code GET buyer/transactions/:id/invoice}, an HTML page the request needs the session's token
 * for, so it is fetched here and shown in a WebView). "Cetak" and the page's own button print it or save it as PDF.
 * Args: transactionId, and referenceNumber (the title and the PDF's name).
 */
public class InvoiceFragment extends Fragment {

    private FragmentInvoiceBinding binding;
    private String referenceNumber;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInvoiceBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        String transactionId = requireArguments().getString("transactionId", "");
        referenceNumber = requireArguments().getString("referenceNumber", "");
        AppBars.setup(this, binding.appBar, TextUtils.isEmpty(referenceNumber)
                ? getString(R.string.orders_invoice) : referenceNumber);
        binding.appBar.toolbar.inflateMenu(R.menu.menu_invoice);
        binding.appBar.toolbar.getMenu().findItem(R.id.actionPrint).setEnabled(false);
        binding.appBar.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.actionPrint) {
                print();
                return true;
            }
            return false;
        });

        WebView page = binding.page;
        // only for the page's "Cetak / simpan PDF" button: window.print() does nothing in a WebView
        page.getSettings().setJavaScriptEnabled(true);
        page.addJavascriptInterface(new PrintBridge(), "LaukPauk");
        page.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                v.evaluateJavascript("window.print = function () { LaukPauk.print(); };", null);
                if (binding != null) {
                    binding.progress.setVisibility(View.GONE);
                    binding.page.setVisibility(View.VISIBLE);
                    binding.appBar.toolbar.getMenu().findItem(R.id.actionPrint).setEnabled(true);
                }
            }
        });

        AppContainer.from(requireContext()).transactionRepository.invoice(transactionId, result -> {
            if (binding == null) {
                return;
            }
            if (!result.isSuccess() || TextUtils.isEmpty(result.data)) {
                binding.progress.setVisibility(View.GONE);
                binding.error.setVisibility(View.VISIBLE);
                binding.error.setText(R.string.orders_invoice_failed);
                return;
            }
            binding.page.loadDataWithBaseURL(ServerPath.baseURL(), result.data, "text/html", "utf-8", null);
        });
    }

    private void print() {
        if (binding == null) {
            return;
        }
        PrintManager printer = (PrintManager) requireContext().getSystemService(Context.PRINT_SERVICE);
        String name = "Invoice " + (TextUtils.isEmpty(referenceNumber) ? "" : referenceNumber);
        printer.print(name.trim(), binding.page.createPrintDocumentAdapter(name.trim()),
                new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
    }

    /** {@code LaukPauk.print()} from the page: on the main thread. */
    private final class PrintBridge {
        @JavascriptInterface
        public void print() {
            View root = binding == null ? null : binding.getRoot();
            if (root != null) {
                root.post(InvoiceFragment.this::print);
            }
        }
    }

    @Override
    public void onDestroyView() {
        binding.page.removeJavascriptInterface("LaukPauk");
        binding.page.destroy();
        super.onDestroyView();
        binding = null;
    }
}
