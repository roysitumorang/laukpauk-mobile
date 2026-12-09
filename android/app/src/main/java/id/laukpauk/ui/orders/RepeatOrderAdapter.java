package id.laukpauk.ui.orders;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import id.laukpauk.R;
import java.util.List;

import id.laukpauk.data.model.orders.BuyerTransactionItem;
import id.laukpauk.databinding.ItemOrdersRoItemBinding;
import id.laukpauk.databinding.ItemOrdersRoBinding;
import id.laukpauk.util.Currency;

/** The single card of Repeat Order: the old transaction's items (ItemTransaksiRO.dart). */
public class RepeatOrderAdapter extends ListAdapter<List<BuyerTransactionItem>, RepeatOrderAdapter.Holder> {

    private static final DiffUtil.ItemCallback<List<BuyerTransactionItem>> DIFF =
            new DiffUtil.ItemCallback<List<BuyerTransactionItem>>() {
        @Override
        public boolean areItemsTheSame(@NonNull List<BuyerTransactionItem> a, @NonNull List<BuyerTransactionItem> b) {
            return true;
        }

        @Override
        public boolean areContentsTheSame(@NonNull List<BuyerTransactionItem> a,
                                          @NonNull List<BuyerTransactionItem> b) {
            return false;
        }
    };

    public RepeatOrderAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemOrdersRoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(getItem(position));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemOrdersRoBinding b;

        Holder(ItemOrdersRoBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        /** Each item as bought: name, quantity and unit, the subtotal it cost then, and the buyer's note. */
        void bind(List<BuyerTransactionItem> items) {
            Context ctx = b.getRoot().getContext();
            LayoutInflater inflater = LayoutInflater.from(ctx);
            b.itemsContainer.removeAllViews();
            for (BuyerTransactionItem item : items) {
                ItemOrdersRoItemBinding row = ItemOrdersRoItemBinding.inflate(inflater, b.itemsContainer, false);
                row.name.setText(ctx.getString(R.string.orders_ro_item_format, OrderUi.nz(item.productName),
                        item.quantity, OrderUi.nz(item.stockUnit)));
                row.total.setText(Currency.formatRupiah(item.subtotal, 0));
                String note = OrderUi.nz(item.buyerNote).trim();
                row.note.setVisibility(note.isEmpty() ? View.GONE : View.VISIBLE);
                row.note.setText(ctx.getString(R.string.orders_note_format, note));
                b.itemsContainer.addView(row.getRoot());
            }
        }
    }
}
