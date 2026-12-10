package id.laukpauk.ui.promo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Locale;

import id.laukpauk.R;
import id.laukpauk.data.model.promotion.BuyerPromotionItem;
import id.laukpauk.databinding.ItemBuyerPromotionItemBinding;
import id.laukpauk.ui.common.Images;
import id.laukpauk.util.Currency;

/** The Promo grid cards: a product promotion item at its promo price. */
public class PromoAdapter extends ListAdapter<BuyerPromotionItem, PromoAdapter.Holder> {

    public interface Listener {
        void onOpen(BuyerPromotionItem item);

        void onBuy(BuyerPromotionItem item);
    }

    private final Listener listener;

    public PromoAdapter(Listener listener) {
        super(new DiffUtil.ItemCallback<BuyerPromotionItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull BuyerPromotionItem a, @NonNull BuyerPromotionItem b) {
                return String.valueOf(a.id).equals(String.valueOf(b.id));
            }

            @Override
            public boolean areContentsTheSame(@NonNull BuyerPromotionItem a, @NonNull BuyerPromotionItem b) {
                return a.promoPrice == b.promoPrice && a.sellingPrice == b.sellingPrice && a.isBought() == b.isBought()
                        && a.maxQuantityPerBuyer == b.maxQuantityPerBuyer
                        && String.valueOf(a.productName).equals(String.valueOf(b.productName))
                        && String.valueOf(a.productPhoto).equals(String.valueOf(b.productPhoto))
                        && String.valueOf(a.description).equals(String.valueOf(b.description));
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemBuyerPromotionItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(getItem(position), listener);
    }

    static class Holder extends RecyclerView.ViewHolder {
        private final ItemBuyerPromotionItemBinding b;

        Holder(ItemBuyerPromotionItemBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(BuyerPromotionItem item, Listener listener) {
            Images.url(b.photo, item.productPhoto == null ? "" : item.productPhoto);

            double percentage = item.savingPercent();
            if (percentage >= 0.1) {
                b.saving.setVisibility(View.VISIBLE);
                b.saving.setText(b.getRoot().getContext().getString(R.string.promo_saving,
                        String.format(Locale.US, "%.1f", percentage)));
            } else {
                b.saving.setVisibility(View.GONE);
            }
            // bought once already: the next order is at the normal price
            b.max.setText(item.isBought()
                    ? b.getRoot().getContext().getString(R.string.promo_bought)
                    : b.getRoot().getContext().getString(R.string.promo_max, String.valueOf(item.maxQuantityPerBuyer)));

            b.name.setText(item.productName + (item.stockUnit == null ? "" : " · " + item.stockUnit));
            boolean hasDesc = item.description != null && !item.description.isEmpty();
            b.descriptionScroll.setVisibility(hasDesc ? View.VISIBLE : View.GONE);
            b.description.setText(item.description);

            b.netPrice.setText(Currency.formatRupiah(item.promoPrice, 0));
            b.grossPrice.setText(Currency.formatRupiah(item.sellingPrice, 0));
            b.grossPrice.setPaintFlags(b.grossPrice.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);

            b.card.setOnClickListener(v -> listener.onOpen(item));
            b.buy.setOnClickListener(v -> listener.onBuy(item));
        }
    }
}
