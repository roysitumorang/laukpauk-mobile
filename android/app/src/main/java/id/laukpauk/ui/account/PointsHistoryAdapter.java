package id.laukpauk.ui.account;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import id.laukpauk.R;
import id.laukpauk.data.model.account.BuyerPoint;
import id.laukpauk.databinding.ItemAccountPointsHistoryBinding;
import id.laukpauk.ui.common.Images;
import id.laukpauk.util.Currency;

/** One row of the points history ({@code GET buyer/points}): its description, transaction and points. */
public class PointsHistoryAdapter extends ListAdapter<BuyerPoint, PointsHistoryAdapter.Holder> {

    public PointsHistoryAdapter() {
        super(new DiffUtil.ItemCallback<BuyerPoint>() {
            @Override
            public boolean areItemsTheSame(@NonNull BuyerPoint a, @NonNull BuyerPoint b) {
                return safe(a.id).equals(safe(b.id));
            }

            @Override
            public boolean areContentsTheSame(@NonNull BuyerPoint a, @NonNull BuyerPoint b) {
                return a.amount == b.amount && safe(a.description).equals(safe(b.description));
            }
        });
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemAccountPointsHistoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BuyerPoint item = getItem(position);
        ItemAccountPointsHistoryBinding b = holder.binding;
        Images.asset(b.icon, "points.png");
        b.value.setText(Currency.formatRupiah(item.amount, 0));
        b.value.setTextColor(ContextCompat.getColor(b.getRoot().getContext(),
                item.amount >= 0 ? R.color.text_success : R.color.text_danger));
        b.remarks.setText(safe(item.description));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemAccountPointsHistoryBinding binding;

        Holder(ItemAccountPointsHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
