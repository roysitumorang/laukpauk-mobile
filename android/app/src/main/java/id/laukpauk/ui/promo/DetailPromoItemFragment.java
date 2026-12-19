package id.laukpauk.ui.promo;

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
import id.laukpauk.data.model.promotion.BuyerPromotion;
import id.laukpauk.data.model.promotion.BuyerPromotionItem;
import id.laukpauk.databinding.FragmentDetailPromoItemBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.product.ProductActions;
import id.laukpauk.util.Currency;

/**
 * A product promotion's item: photo, product, the promo price for its unit, the promotion and its note, and "Beli".
 * Arguments: {@link #ARG_PROMOTION_ID}, and {@link #ARG_PROMOTION_ITEM_ID} (its first item when missing, e.g. from
 * a banner).
 */
public class DetailPromoItemFragment extends Fragment {

    public static final String ARG_PROMOTION_ID = "promotionId";
    public static final String ARG_PROMOTION_ITEM_ID = "idPromotionItem";


    private FragmentDetailPromoItemBinding binding;
    private String itemId;
    private DetailPromoItemViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDetailPromoItemBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        String promotionId = requireArguments().getString(ARG_PROMOTION_ID, "");
        itemId = requireArguments().getString(ARG_PROMOTION_ITEM_ID);
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new DetailPromoItemViewModel(c.promoRepository, promotionId)))
                .get(DetailPromoItemViewModel.class);

        binding.header.bind(this);
        Images.asset(binding.notFoundImage, "empty.png");
        Images.asset(binding.yuhu.yuhuImage, "icons/scale.png");
        binding.refresh.setOnRefreshListener(viewModel::load);

        viewModel.getDetail().observe(getViewLifecycleOwner(), this::render);
        if (viewModel.getDetail().getValue() == null) {
            viewModel.load();
        }
    }

    private void render(Resource<BuyerPromotion> res) {
        if (res == null) {
            return;
        }
        boolean loading = res.isLoading();
        binding.progress.setVisibility(loading && !binding.refresh.isRefreshing() ? View.VISIBLE : View.GONE);
        if (loading) {
            return;
        }
        binding.refresh.setRefreshing(false);
        BuyerPromotion promotion = res.isSuccess() ? res.data : null;
        BuyerPromotionItem item = promotion == null ? null : itemOf(promotion);
        if (item == null) {
            binding.content.setVisibility(View.GONE);
            binding.notFound.setVisibility(View.VISIBLE);
            return;
        }
        binding.notFound.setVisibility(View.GONE);
        binding.content.setVisibility(View.VISIBLE);

        Images.url(binding.photo, nn(item.productPhoto));
        binding.productName.setText(nn(item.productName).toUpperCase(Locale.ROOT));
        binding.category.setText(nn(item.productCategoryName).toUpperCase(Locale.ROOT));
        binding.action.setVisibility(View.VISIBLE);
        binding.action.setText(R.string.promo_buy);
        binding.action.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.brand_dark)));
        binding.action.setOnClickListener(v -> ProductActions.buy(this, nn(item.productId), nn(item.productName)));

        // a listed promotion is running; bought once already, the next order is at the normal price
        binding.promoBox.setBackgroundResource(item.isBought() ? R.drawable.bg_promo_inactive : R.drawable.bg_promo_active);
        binding.promoName.setText(nn(promotion.name));
        binding.promoPrice.setText(Currency.formatRupiah(item.promoPrice, 0));
        binding.special.setText(getString(R.string.promo_special, nn(item.stockUnit)) + " · "
                + getString(item.isBought() ? R.string.promo_bought : R.string.promo_max, String.valueOf(item.maxQuantityPerBuyer)));
        binding.promoDescription.setText(nn(promotion.description));
        binding.inactive.setVisibility(View.GONE);

        setNote(binding.productDescription, "");
        setNote(binding.promoNote, nn(item.description));
    }

    /** The item asked for, else the promotion's first. */
    private BuyerPromotionItem itemOf(BuyerPromotion promotion) {
        if (promotion.items == null || promotion.items.isEmpty()) {
            return null;
        }
        for (BuyerPromotionItem item : promotion.items) {
            if (itemId != null && itemId.equals(item.id)) {
                return item;
            }
        }
        return promotion.items.get(0);
    }

    /** Muted text, or an italic "Tidak ada deskripsi produk" placeholder. */
    private void setNote(android.widget.TextView view, String text) {
        boolean empty = text.isEmpty();
        view.setText(empty ? getString(R.string.promo_no_description) : text);
        view.setTypeface(null, empty ? android.graphics.Typeface.ITALIC : android.graphics.Typeface.NORMAL);
    }

    private static String nn(String s) {
        return s == null ? "" : s;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
