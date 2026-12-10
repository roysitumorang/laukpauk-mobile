package id.laukpauk.ui.checkout;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import id.laukpauk.R;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.util.Currency;
import id.laukpauk.databinding.FragmentOrderSuccessBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.ui.common.Images;

/**
 * BuatOrderanBerhasil.dart: the order was placed ({@code POST buyer/transactions}). Arguments: {@link #ARG_TRANSACTION}
 * (the transaction as JSON text), {@code removeTransactionSession}.
 */
public class OrderSuccessFragment extends Fragment {

    /** The new transaction ({@link BuyerTransaction}) as JSON text. */
    public static final String ARG_TRANSACTION = "transaction";

    private FragmentOrderSuccessBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOrderSuccessBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        BuyerTransaction t = c.apiClient.fromJson(requireArguments().getString(ARG_TRANSACTION), BuyerTransaction.class);
        binding.paymentInfo.setText(paymentInfo(t));
        id.laukpauk.ui.orders.PaymentPanel.bind(this, binding.paymentPanel, t);
        if (savedInstanceState == null && requireArguments().getBoolean("removeTransactionSession", false)) {
            c.cartRepository.clearTransactionSession(res -> { });
        }
        Images.asset(binding.image, "buatOrderanBerhasil.png");
        binding.btnShopAgain.setOnClickListener(v -> CheckoutNav.goHome(this, false));
        binding.btnDetail.setOnClickListener(v -> {
            String id = t != null ? t.id : null;
            Bundle args = new Bundle();
            args.putString("idTransaksi", id == null ? "" : id);
            NavHostFragment.findNavController(this).navigate(R.id.transactionDetailFragment, args);
        });
    }

    /** Order number, amount and channel (or "already paid"), one per line; the payment panel shows how to pay. */
    private String paymentInfo(@Nullable BuyerTransaction t) {
        if (t == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        line(sb, t.referenceNumber, R.string.checkout_success_reference);
        if (t.paymentAmount <= 0) {
            line(sb, getString(R.string.checkout_success_paid), 0);
            return sb.toString();
        }
        line(sb, Currency.formatRupiah(t.paymentAmount, 0), R.string.checkout_success_amount);
        line(sb, t.paymentChannelName, R.string.checkout_success_channel);
        return sb.toString();
    }

    private void line(StringBuilder sb, @Nullable String value, int format) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        if (sb.length() > 0) {
            sb.append('\n');
        }
        sb.append(format == 0 ? value : getString(format, value));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
