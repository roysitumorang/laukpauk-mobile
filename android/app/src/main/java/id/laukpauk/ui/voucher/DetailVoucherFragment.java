package id.laukpauk.ui.voucher;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.util.Locale;

import id.laukpauk.R;
import id.laukpauk.data.Resource;
import id.laukpauk.data.model.voucher.Voucher;
import id.laukpauk.databinding.FragmentDetailVoucherBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.AppBars;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.util.Currency;

/** One voucher's detail, with "Gunakan" / "Batalkan". Argument: voucherId. */
public class DetailVoucherFragment extends Fragment {

    private FragmentDetailVoucherBinding binding;
    private DetailVoucherViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDetailVoucherBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        final String voucherId = requireArguments().getString("voucherId", "");
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new DetailVoucherViewModel(c.voucherRepository, voucherId)))
                .get(DetailVoucherViewModel.class);
        AppBars.setup(this, binding.appBar, getString(R.string.voucher_detail_title));
        Images.asset(binding.notFoundImage, "empty.png");
        binding.refresh.setColorSchemeResources(R.color.brand_dark);
        binding.refresh.setOnRefreshListener(viewModel::load);

        viewModel.getDetail().observe(getViewLifecycleOwner(), res -> render());
        viewModel.getUsedVoucherId().observe(getViewLifecycleOwner(), used -> render());
        viewModel.load();
    }

    private void render() {
        Resource<Voucher> res = viewModel.getDetail().getValue();
        if (res == null) {
            return;
        }
        boolean loading = res.isLoading();
        binding.progress.setVisibility(loading && !binding.refresh.isRefreshing() ? View.VISIBLE : View.GONE);
        if (loading) {
            return;
        }
        binding.refresh.setRefreshing(false);
        final Voucher v = res.data;
        if (v == null) {
            binding.content.setVisibility(View.GONE);
            binding.notFound.setVisibility(View.VISIBLE);
            return;
        }
        binding.notFound.setVisibility(View.GONE);
        binding.content.setVisibility(View.VISIBLE);

        String type = getString(v.typeLabel());
        boolean used = viewModel.isThisVoucherUsed();

        Images.url(binding.photo, Images.voucher(v.photo));
        binding.name.setText(v.name);
        binding.type.setText(type.toUpperCase(Locale.ROOT));
        binding.explanation.setText(v.isDeliveryCost() ? R.string.voucher_shipping_type : R.string.voucher_shopping_type);
        binding.value.setText(Currency.formatRupiah(v.value, 0));
        binding.code.setText(v.code == null ? "" : v.code.toUpperCase(Locale.ROOT));
        binding.minimum.setText(Currency.formatRupiah(v.minimumShopping, 0));
        binding.maxUsage.setText(getString(R.string.voucher_times_used, Currency.formatUnit(v.quotaPerBuyer)));
        binding.valid.setText(getString(R.string.voucher_valid_range_time, v.validFrom(), v.validUntil(), v.timeFrom(), v.timeUntil(), v.zone()).trim());
        binding.description.setText(v.description);
        String excluded = excludedProductsText(v);
        binding.labelExcluded.setVisibility(excluded.isEmpty() ? View.GONE : View.VISIBLE);
        binding.excluded.setVisibility(excluded.isEmpty() ? View.GONE : View.VISIBLE);
        binding.excluded.setText(excluded);

        binding.toggle.setText(used ? R.string.voucher_cancel_use : R.string.voucher_use);
        binding.toggle.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                used ? R.color.text_danger : R.color.brand_dark)));
        binding.toggle.setOnClickListener(x -> {
            boolean nowUsed = viewModel.toggle();
            String name = v.name == null ? "" : v.name;
            Messages.snack(this, getString(nowUsed ? R.string.voucher_used_message
                    : R.string.voucher_cancelled_message, name));
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /** The products the voucher doesn't apply to, one "• name" per line (empty when none). */
    static String excludedProductsText(Voucher v) {
        StringBuilder sb = new StringBuilder();
        if (v.excludedProducts != null) {
            for (Voucher.ExcludedProduct p : v.excludedProducts) {
                if (p == null || p.productName == null || p.productName.trim().isEmpty()) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append("• ").append(p.productName.trim());
            }
        }
        return sb.toString();
    }
}
