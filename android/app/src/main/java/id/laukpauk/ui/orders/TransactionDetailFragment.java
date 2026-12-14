package id.laukpauk.ui.orders;

import java.util.Map;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;


import id.laukpauk.R;
import id.laukpauk.data.Resource;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.databinding.FragmentTransactionDetailBinding;
import id.laukpauk.databinding.ItemOrdersBreakdownRowBinding;
import id.laukpauk.data.model.event.TransactionEvent;
import id.laukpauk.data.repository.EventRepository;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.AppBars;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.util.Currency;
import id.laukpauk.util.Environment;
import id.laukpauk.util.Json;

/** DetailTransaksi.dart: one transaction ({@code GET buyer/transactions/:id}). Arg: idTransaksi. */
public class TransactionDetailFragment extends Fragment {

    private FragmentTransactionDetailBinding binding;
    private TransactionDetailViewModel viewModel;
    private TransactionItemViewModel itemsViewModel;
    private String transactionId;
    private BuyerTransaction current;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTransactionDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        transactionId = requireArguments().getString("idTransaksi", "");
        AppBars.setup(this, binding.appBar, getString(R.string.orders_transaction_detail));
        viewModel = new ViewModelProvider(this, ViewModelFactory.of(() -> new TransactionDetailViewModel(
                c.transactionRepository, c.settingRepository, transactionId)))
                .get(TransactionDetailViewModel.class);
        itemsViewModel = new ViewModelProvider(this, ViewModelFactory.of(
                () -> new TransactionItemViewModel(c.transactionRepository, transactionId)))
                .get(TransactionItemViewModel.class);
        TransactionItemBinder.bind(this, binding.items, itemsViewModel);

        binding.empty.emptyText.setText(R.string.orders_detail_not_found);
        binding.refresh.setOnRefreshListener(() -> viewModel.load());
        // the buyer's event stream says when this order changes (paid, processed, shipped, ...)
        c.eventRepository.listen(getViewLifecycleOwner(), new EventRepository.Listener() {
            @Override
            public void onTransaction(@NonNull TransactionEvent event) {
                if (transactionId.equals(event.id)) {
                    viewModel.load();
                }
            }

            @Override
            public void onReconnected() {
                viewModel.load();
            }
        });
        binding.viewInvoice.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("idTransaksi", transactionId);
            args.putString("nomorTransaksi", current == null || current.referenceNumber == null ? "" : current.referenceNumber);
            NavHostFragment.findNavController(this).navigate(R.id.invoiceFragment, args);
        });
        binding.btnOrderAgain.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("idTransaksi", transactionId);
            NavHostFragment.findNavController(this).navigate(R.id.repeatOrderFragment, args);
        });
        binding.btnReceived.setOnClickListener(v -> OrderUi.confirmReceived(this, this::onReceived));
        binding.btnSimulatePayment.setOnClickListener(v -> onSimulatePayment());

        viewModel.getDetail().observe(getViewLifecycleOwner(), this::onDetail);
        viewModel.getBankAccount().observe(getViewLifecycleOwner(), r -> {
            if (current != null) {
                renderStatus(current);
            }
        });
    }

    private void onDetail(Resource<BuyerTransaction> res) {
        if (res == null) {
            return;
        }
        if (res.isLoading()) {
            binding.loading.setVisibility(binding.refresh.isRefreshing() ? View.GONE : View.VISIBLE);
            return;
        }
        binding.loading.setVisibility(View.GONE);
        binding.refresh.setRefreshing(false);
        current = res.isSuccess() ? res.data : null;
        binding.content.setVisibility(current != null ? View.VISIBLE : View.GONE);
        binding.empty.getRoot().setVisibility(current != null ? View.GONE : View.VISIBLE);
        if (current == null) {
            return;
        }
        renderStatus(current);
        renderBreakdown(current);
        itemsViewModel.show(current);
        // a cancelled order: what its cancellation gave back to the wallet and points (none for an unpaid order that
        // used neither)
        boolean refunded = current.isCancelled() && (current.cancellationRefund > 0 || current.pointsRefund > 0);
        binding.refundSlot.setVisibility(refunded ? View.VISIBLE : View.GONE);
        binding.refundBox.setVisibility(refunded ? View.VISIBLE : View.GONE);
        if (refunded) {
            binding.walletRefund.setVisibility(current.cancellationRefund > 0 ? View.VISIBLE : View.GONE);
            binding.walletRefund.setText(getString(R.string.orders_wallet_refund_format,
                    Currency.formatRupiah(current.cancellationRefund, 0)));
            binding.pointsRefund.setVisibility(current.pointsRefund > 0 ? View.VISIBLE : View.GONE);
            binding.pointsRefund.setText(getString(R.string.orders_points_refund_format,
                    Currency.formatUnit(current.pointsRefund)));
        }
    }

    private void renderStatus(BuyerTransaction t) {
        boolean cancelled = t.isCancelled();

        binding.progressGroup.setVisibility(cancelled ? View.GONE : View.VISIBLE);
        binding.steps.setup(OrderUi.step(t.status), 39f, 15f, false);
        binding.btnOrderAgain.setVisibility(t.canOrderAgain() ? View.VISIBLE : View.GONE);
        binding.btnReceived.setVisibility(OrderUi.canConfirmReceived(t) ? View.VISIBLE : View.GONE);
        binding.statusText.setText(getString(R.string.orders_status_format,
                OrderUi.statusLabel(requireContext(), t.displayStatus()).toUpperCase()));
        binding.noteBox.setVisibility(t.status == BuyerTransaction.STATUS_SHIPPED ? View.VISIBLE : View.GONE);
        binding.number.setText(OrderUi.nz(t.referenceNumber));
        binding.method.setText(OrderUi.nz(t.paymentChannelName));

        // manual bank transfer guide: no such channel any more
        binding.howToPay.setVisibility(View.GONE);
        binding.howToPay.setOnClickListener(v -> openTransferBank(t));

        String note = OrderUi.nz(t.buyerNote);
        binding.noteGroup.setVisibility(note.isEmpty() ? View.GONE : View.VISIBLE);
        binding.note.setText(note);

        String giftName = OrderUi.nz(t.giftName);
        binding.giftGroup.setVisibility(giftName.isEmpty() ? View.GONE : View.VISIBLE);
        binding.giftName.setText(giftName);
        binding.giftDescription.setText(OrderUi.nz(t.giftDescription));
        if (t.giftPhoto != null && !t.giftPhoto.isEmpty()) {
            id.laukpauk.ui.common.Images.url(binding.giftPhoto, t.giftPhoto);
        } else {
            binding.giftPhoto.setImageResource(R.drawable.ic_gift);
        }

        String complaint = OrderUi.nz(t.complaint);
        binding.complaintBox.setVisibility(complaint.isEmpty() ? View.GONE : View.VISIBLE);
        binding.complaint.setText(complaint);

        binding.reasonBox.setVisibility(cancelled ? View.VISIBLE : View.GONE);
        String reason = OrderUi.nz(t.cancellationReason);
        if (reason.isEmpty()) {
            binding.reason.setText(R.string.orders_without_description);
            binding.reason.setTextColor(requireContext().getColor(R.color.text_muted));
            binding.reason.setTypeface(binding.reason.getTypeface(), android.graphics.Typeface.ITALIC);
        } else {
            binding.reason.setText(reason);
            binding.reason.setTextColor(requireContext().getColor(R.color.nearly_black));
        }
    }

    private void openTransferBank(BuyerTransaction t) {
        String[] acct = viewModel.getBankAccount().getValue();
        Map<String, Object> payment = Json.of(
                "totalBayar", OrderUi.total(t),
                "nomorRekening", acct != null ? acct[0] : getString(R.string.orders_bank_account_placeholder),
                "pemilikNomorRekening", acct != null ? acct[1] : getString(R.string.orders_owner_placeholder),
                "idTransaksi", transactionId,
                "nomorTransaksi", OrderUi.nz(t.referenceNumber));
        Map<String, Object> responseCheckout = Json.of("idTransaksi", transactionId, "paymentResponse", payment);
        Map<String, Object> data = Json.of("responseCheckout", responseCheckout);
        Bundle args = new Bundle();
        args.putString("returnedDataFromCheckout", Json.toJson(data));
        NavHostFragment.findNavController(this).navigate(R.id.transferBankFragment, args);
    }

    private void addRow(int label, String value, boolean bold) {
        ItemOrdersBreakdownRowBinding row = ItemOrdersBreakdownRowBinding.inflate(LayoutInflater.from(requireContext()),
                binding.breakdown, false);
        row.label.setText(label);
        row.value.setText(value);
        if (bold) {
            row.label.setTypeface(row.label.getTypeface(), android.graphics.Typeface.BOLD);
            row.value.setTypeface(row.value.getTypeface(), android.graphics.Typeface.BOLD);
        }
        binding.breakdown.addView(row.getRoot());
    }

    private static String minus(Fragment f, long amount) {
        return f.getString(R.string.orders_minus_format, Currency.formatRupiah(amount, 0));
    }

    private void renderBreakdown(BuyerTransaction t) {
        binding.address.setText(OrderUi.nz(t.deliveryStreetAddress));
        String addressNote = OrderUi.nz(t.deliveryStreetAddressNote).trim();
        binding.addressDetailGroup.setVisibility(addressNote.isEmpty() ? View.GONE : View.VISIBLE);
        binding.addressDetail.setText(addressNote);
        binding.schedule.setText(getString(R.string.orders_schedule_format,
                OrderUi.format(t.deliveryDatetime, getString(R.string.orders_time_format)),
                OrderUi.format(t.deliveryDatetime, "HH:mm")));

        binding.breakdown.removeAllViews();
        addRow(R.string.orders_shopping_total, Currency.formatRupiah(t.shoppingCost, 0), false);
        if (t.voucherDiscount > 0 && !t.isDeliveryVoucher()) {
            addRow(R.string.orders_shopping_voucher_discount, minus(this, t.voucherDiscount), false);
        }
        addRow(R.string.orders_delivery_fee, Currency.formatRupiah(t.deliveryEstimatedCost, 0), false);
        if (t.voucherDiscount > 0 && t.isDeliveryVoucher()) {
            addRow(R.string.orders_shipping_voucher_discount, minus(this, t.voucherDiscount), false);
        }
        if (t.pointsDiscount > 0) {
            addRow(R.string.orders_points_discount, minus(this, t.pointsDiscount), false);
        }
        if (t.walletDiscount > 0) {
            addRow(R.string.orders_wallet_deduction, minus(this, t.walletDiscount), false);
        }
        addRow(R.string.orders_total_paid, Currency.formatRupiah(t.paymentAmount, 0), true);
        if (t.revisedPaymentAmount != t.paymentAmount) {
            addRow(R.string.orders_revised_total, Currency.formatRupiah(t.revisedPaymentAmount, 0), true);
        }
        if (t.revisionRefund > 0) {
            addRow(R.string.orders_revision_refund, Currency.formatRupiah(t.revisionRefund, 0), false);
        }
        PaymentPanel.bind(this, binding.paymentPanel, t);
        // development builds only: an unpaid order at a payment gateway can be paid by simulation (the backend
        // refuses unless the gateway is in test mode)
        binding.btnSimulatePayment.setVisibility(Environment.isDevelopment() && t.status == BuyerTransaction.STATUS_PENDING
                && t.paymentGateway != null && t.paymentAmount > 0 ? View.VISIBLE : View.GONE);
    }

    /**
     * Development builds: asks the backend to pay the order by simulation. It turns paid once the gateway's
     * notification arrives (usually within seconds), which the buyer's event stream tells, reloading the order.
     */
    private void onSimulatePayment() {
        binding.btnSimulatePayment.setEnabled(false);
        viewModel.simulatePayment(result -> {
            if (!isAdded() || binding == null) {
                return;
            }
            binding.btnSimulatePayment.setEnabled(true);
            if (!result.isSuccess()) {
                Messages.snack(this, getString(R.string.orders_simulate_payment_failed, OrderUi.nz(result.message)));
                return;
            }
            Messages.snack(this, getString(R.string.orders_simulate_payment_sent));
        });
    }

    private void onReceived(String complaint) {
        viewModel.orderReceived(complaint, result -> {
            if (!isAdded()) {
                return;
            }
            boolean ok = result.isSuccess() && Boolean.TRUE.equals(result.data);
            if (ok) {
                viewModel.load();
            }
            Messages.snack(this, getString(!ok ? R.string.orders_received_failed
                    : complaint.isEmpty() ? R.string.orders_received_success : R.string.orders_complaint_sent));
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
