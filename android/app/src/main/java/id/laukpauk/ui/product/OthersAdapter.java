package id.laukpauk.ui.product;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import id.laukpauk.R;
import id.laukpauk.data.model.product.BuyerProduct;
import id.laukpauk.databinding.ItemProductOthersBinding;
import id.laukpauk.ui.common.Images;

/** "Produk Serupa" horizontal tiles: {@code other_products} of {@code GET buyer/products/:id}. */
public class OthersAdapter extends ListAdapter<BuyerProduct, OthersAdapter.Holder> {

    public interface Listener {
        void onOpen(BuyerProduct item);
    }

    private final boolean withBorder;
    private final float nameSizeSp;
    private final int gapDp;
    private final Listener listener;

    public OthersAdapter(boolean withBorder, float nameSizeSp, int gapDp, Listener listener) {
        super(new DiffUtil.ItemCallback<BuyerProduct>() {
            @Override
            public boolean areItemsTheSame(@NonNull BuyerProduct a, @NonNull BuyerProduct b) {
                return TextUtils.equals(a.id, b.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull BuyerProduct a, @NonNull BuyerProduct b) {
                return TextUtils.equals(a.name, b.name) && TextUtils.equals(a.photo, b.photo);
            }
        });
        this.withBorder = withBorder;
        this.nameSizeSp = nameSizeSp;
        this.gapDp = gapDp;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemProductOthersBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(getItem(position));
    }

    class Holder extends RecyclerView.ViewHolder {
        private final ItemProductOthersBinding b;

        Holder(ItemProductOthersBinding b) {
            super(b.getRoot());
            this.b = b;
            float d = b.getRoot().getResources().getDisplayMetrics().density;
            b.name.setTextSize(nameSizeSp);
            ((ViewGroup.MarginLayoutParams) b.name.getLayoutParams()).topMargin = (int) (gapDp * d);
            if (withBorder) {
                b.card.setStrokeColor(ContextCompat.getColor(b.getRoot().getContext(), R.color.brand_dark));
                b.card.setStrokeWidth((int) Math.max(1, 0.5f * d));
            }
        }

        void bind(BuyerProduct item) {
            Images.small(b.image, Images.product(item.photo));
            b.name.setText(item.name);
            b.card.setOnClickListener(v -> listener.onOpen(item));
        }
    }
}
