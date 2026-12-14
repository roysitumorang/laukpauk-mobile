package id.laukpauk.ui.checkout;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.navigation.fragment.NavHostFragment;

import id.laukpauk.R;
import id.laukpauk.data.Resource;
import id.laukpauk.data.model.event.TransactionEvent;
import id.laukpauk.data.repository.EventRepository;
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
        bindPayment(t);
        // the buyer's event stream says when the order is paid (or changes otherwise): the payment is shown again
        if (t != null && t.id != null) {
            c.eventRepository.listen(getViewLifecycleOwner(), new EventRepository.Listener() {
                @Override
                public void onTransaction(@NonNull TransactionEvent event) {
                    if (t.id.equals(event.id)) {
                        reload(c, t.id);
                    }
                }

                @Override
                public void onReconnected() {
                    reload(c, t.id);
                }
            });
        }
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

    private void bindPayment(@Nullable BuyerTransaction t) {
        binding.paymentInfo.setText(paymentInfo(t));
        id.laukpauk.ui.orders.PaymentPanel.bind(this, binding.paymentPanel, t);
    }

    /** Loads the order again and shows its payment; a failure keeps what is shown. */
    private void reload(AppContainer c, String transactionId) {
        LiveData<Resource<BuyerTransaction>> live = c.transactionRepository.getBuyerTransaction(transactionId);
        live.observe(getViewLifecycleOwner(), new Observer<>() {
            @Override
            public void onChanged(Resource<BuyerTransaction> r) {
                if (r.status == Resource.Status.LOADING) {
                    return;
                }
                live.removeObserver(this);
                if (r.isSuccess() && r.data != null && binding != null) {
                    bindPayment(r.data);
                }
            }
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
