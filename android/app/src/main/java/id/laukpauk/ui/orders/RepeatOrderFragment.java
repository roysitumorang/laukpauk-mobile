package id.laukpauk.ui.orders;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.R;
import id.laukpauk.data.Resource;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.model.orders.BuyerTransactionItem;
import id.laukpauk.databinding.FragmentRepeatOrderBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Messages;

/** "Pesan Lagi": a past order's items, to put in the cart again. Args: transactionId. */
public class RepeatOrderFragment extends Fragment {

    private FragmentRepeatOrderBinding binding;
    private RepeatOrderViewModel viewModel;
    private RepeatOrderAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRepeatOrderBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        String transactionId = requireArguments().getString("transactionId", "");
        viewModel = new ViewModelProvider(this, ViewModelFactory.of(() -> new RepeatOrderViewModel(
                c.transactionRepository, c.cartRepository, transactionId))).get(RepeatOrderViewModel.class);

        binding.header.bind(this);
        adapter = new RepeatOrderAdapter();
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        binding.refresh.setOnRefreshListener(() -> viewModel.refresh());
        binding.fab.setOnClickListener(v -> viewModel.addToCart(result -> {
            if (!isAdded()) {
                return;
            }
            RepeatOrderViewModel.Added added = result.isSuccess() ? result.data : null;
            if (added == null) {
                Messages.snack(this, getString(R.string.orders_ro_failed));
            } else if (!added.anyAdded) {
                Messages.snack(this, getString(R.string.orders_ro_none_available));
            } else if (added.skippedNames.isEmpty()) {
                Messages.cartSnack(this, getString(R.string.orders_ro_success));
            } else {
                Messages.cartSnack(this, getString(R.string.orders_ro_success) + " "
                        + getString(R.string.orders_ro_skipped_format, android.text.TextUtils.join(", ", added.skippedNames)));
            }
        }));

        viewModel.getDetail().observe(getViewLifecycleOwner(), this::onDetail);
        viewModel.getProcessing().observe(getViewLifecycleOwner(), busy -> {
            boolean b = Boolean.TRUE.equals(busy);
            binding.fabProgress.setVisibility(b ? View.VISIBLE : View.GONE);
            binding.fabIcon.setVisibility(b ? View.GONE : View.VISIBLE);
        });
    }

    /** The number, and the items that can be bought again (those with a variant); none shows the empty note. */
    private void onDetail(@Nullable Resource<BuyerTransaction> res) {
        if (res == null) {
            return;
        }
        boolean loading = res.isLoading();
        binding.itemsProgress.setVisibility(loading && !binding.refresh.isRefreshing()
                && binding.body.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE);
        if (loading) {
            binding.fab.setVisibility(View.GONE);
            return;
        }
        binding.refresh.setRefreshing(false);
        binding.progress.setVisibility(View.GONE);
        binding.body.setVisibility(View.VISIBLE);
        BuyerTransaction t = res.isSuccess() ? res.data : null;
        String number = t == null ? "#" : "#" + OrderUi.nz(t.referenceNumber);
        binding.transactionNumber.setText(getString(R.string.orders_transaction_number_format, number));
        List<BuyerTransactionItem> items = new ArrayList<>();
        if (t != null && t.items != null) {
            for (BuyerTransactionItem item : t.items) {
                if (item != null && item.productVariantId != null && item.quantity > 0) {
                    items.add(item);
                }
            }
        }
        boolean empty = items.isEmpty();
        binding.emptyGroup.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.fab.setVisibility(empty ? View.GONE : View.VISIBLE);
        adapter.submitList(empty ? null : java.util.Collections.singletonList(items),
                () -> adapter.notifyDataSetChanged());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
