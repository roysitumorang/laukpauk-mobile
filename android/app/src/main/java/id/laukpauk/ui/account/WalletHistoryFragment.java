package id.laukpauk.ui.account;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.tabs.TabLayout;

import java.util.List;
import java.util.Locale;

import id.laukpauk.R;
import id.laukpauk.data.model.account.BuyerPayout;
import id.laukpauk.data.model.account.BuyerWallet;
import id.laukpauk.data.repository.UserRepository;
import id.laukpauk.databinding.DialogWalletPayoutBinding;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.util.Currency;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import id.laukpauk.databinding.FragmentWalletHistoryBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.AppBars;
import id.laukpauk.ui.common.AuthGate;

/** Wallet history. Argument: walletType (MainRouter.WALLET_TYPE_DISCOUNT opens the discounts). */
public class WalletHistoryFragment extends Fragment {

    private FragmentWalletHistoryBinding binding;
    private WalletHistoryViewModel viewModel;
    private boolean started;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWalletHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppBars.setup(this, binding.appBar, getString(R.string.account_wallet_title));
        AppContainer c = AppContainer.from(requireContext());
        String arg = requireArguments().getString("walletType");
        int initial = 0;
        if (arg != null) {
            String lc = arg.toLowerCase(Locale.ROOT);
            // referral points are in the points history now: a referral link opens all
            initial = lc.equals(id.laukpauk.ui.startup.MainRouter.WALLET_TYPE_DISCOUNT) ? 1 : 0;
        }
        final int initialType = initial;
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new WalletHistoryViewModel(c.userRepository, c.settingRepository,
                        initialType)))
                .get(WalletHistoryViewModel.class);
        WalletHistoryAdapter adapter = new WalletHistoryAdapter();
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        // the list sits in the scroll view: its end is the scroll view's end
        binding.scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                    if (scrollY > oldScrollY && !v.canScrollVertically(1)) {
                        viewModel.loadMore();
                    }
                });

        int[] labels = {R.string.account_wallet_tab_all, R.string.account_wallet_tab_deduction,
                R.string.account_wallet_tab_refund};
        for (int label : labels) {
            binding.tabs.addTab(binding.tabs.newTab().setText(getString(label)));
        }
        TabLayout.Tab selected = binding.tabs.getTabAt(viewModel.getType().getValue() == null ? 0
                : viewModel.getType().getValue());
        if (selected != null) {
            selected.select();
        }
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.selectType(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        binding.refresh.setOnRefreshListener(viewModel::load);
        binding.payoutButton.setOnClickListener(v -> showPayoutForm());
        started = false;
        AuthGate.require(this, () -> start(adapter));
    }

    private void start(WalletHistoryAdapter adapter) {
        if (binding == null || started) {
            return;
        }
        started = true;
        viewModel.getHistory().observe(getViewLifecycleOwner(), res -> {
            if (res == null) {
                return;
            }
            boolean loading = res.isLoading();
            binding.progress.setVisibility(loading && !binding.refresh.isRefreshing() ? View.VISIBLE : View.GONE);
            if (loading) {
                adapter.submitList(null);
                binding.empty.setVisibility(View.GONE);
            } else {
                binding.refresh.setRefreshing(false);
                List<BuyerWallet> items = res.data;
                adapter.submitList(items);
                binding.empty.setVisibility(items == null || items.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
        viewModel.getPayout().observe(getViewLifecycleOwner(), this::renderPayout);
        if (!viewModel.isLoaded()) {
            viewModel.load();
        }
    }

    /** The latest payout: waiting (no new one meanwhile), transferred or rejected. */
    private void renderPayout(@Nullable BuyerPayout p) {
        if (binding == null) {
            return;
        }
        boolean pending = p != null && p.status == BuyerPayout.STATUS_PENDING;
        binding.payoutButton.setEnabled(!pending);
        if (p == null) {
            binding.payoutStatus.setText(R.string.account_payout_none);
            return;
        }
        String amount = Currency.formatRupiah(p.amount, 0);
        String account = p.bankName + " " + p.bankAccountNumber;
        if (pending) {
            binding.payoutStatus.setText(getString(R.string.account_payout_pending, amount, account));
        } else if (p.status == BuyerPayout.STATUS_APPROVED) {
            binding.payoutStatus.setText(getString(R.string.account_payout_approved, amount, account,
                    p.transferReference == null ? "-" : p.transferReference));
        } else {
            binding.payoutStatus.setText(getString(R.string.account_payout_rejected, amount,
                    p.rejectionReason == null ? "-" : p.rejectionReason));
        }
    }

    /** "Tarik Dana": the amount and the bank account, typed in for each payout. */
    private void showPayoutForm() {
        DialogWalletPayoutBinding form = DialogWalletPayoutBinding.inflate(getLayoutInflater());
        Long minimum = viewModel.getMinimumPayout().getValue();
        if (minimum != null && minimum > 0) {
            form.amountLayout.setHelperText(getString(R.string.account_payout_minimum,
                    Currency.formatRupiah(minimum, 0)));
        }
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.account_payout_title)
                .setView(form.getRoot())
                .setNegativeButton(R.string.account_payout_cancel, null)
                .setPositiveButton(R.string.account_payout_send, null)
                .show();
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            long amount = parseAmount(text(form.amount));
            boolean ok = true;
            form.amountLayout.setError(null);
            form.bankNameLayout.setError(null);
            form.accountNumberLayout.setError(null);
            form.accountHolderLayout.setError(null);
            if (amount <= 0 || (minimum != null && amount < minimum)) {
                form.amountLayout.setError(getString(R.string.account_payout_minimum,
                        Currency.formatRupiah(minimum == null ? 1 : Math.max(1, minimum), 0)));
                ok = false;
            }
            if (text(form.bankName).isEmpty()) {
                form.bankNameLayout.setError(getString(R.string.account_payout_required));
                ok = false;
            }
            if (!text(form.accountNumber).replace(" ", "").matches("\\d+")) {
                form.accountNumberLayout.setError(getString(R.string.account_payout_account_digits));
                ok = false;
            }
            if (text(form.accountHolder).isEmpty()) {
                form.accountHolderLayout.setError(getString(R.string.account_payout_required));
                ok = false;
            }
            if (!ok) {
                return;
            }
            v.setEnabled(false);
            viewModel.requestPayout(amount, text(form.bankName), text(form.accountNumber), text(form.accountHolder),
                    text(form.note), result -> {
                        if (!isAdded()) {
                            return;
                        }
                        v.setEnabled(true);
                        if (result.isSuccess()) {
                            dialog.dismiss();
                            Messages.snack(this, getString(R.string.account_payout_sent));
                        } else if (UserRepository.PAYOUT_EXCEEDS_WALLET.equals(result.message)) {
                            form.amountLayout.setError(getString(R.string.account_payout_exceeds_wallet));
                        } else if (UserRepository.PAYOUT_PENDING.equals(result.message)) {
                            dialog.dismiss();
                            Messages.snack(this, getString(R.string.account_payout_pending_exists));
                        } else if (result.message != null && result.message.startsWith("amount:")) {
                            form.amountLayout.setError(result.message);
                        } else {
                            Messages.snack(this, getString(R.string.account_payout_failed));
                        }
                    });
        });
    }

    private static String text(android.widget.EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    /** Digits only ("50.000" and "50000" alike); 0 when there are none. */
    static long parseAmount(String value) {
        String digits = value.replaceAll("\\D", "");
        try {
            return digits.isEmpty() ? 0 : Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
