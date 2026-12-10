package id.laukpauk.ui.account;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Locale;

import id.laukpauk.R;
import id.laukpauk.data.model.account.BuyerWallet;
import id.laukpauk.databinding.ItemAccountWalletHistoryBinding;
import id.laukpauk.util.Currency;

/** One row of the wallet history (HistoriDompetItem.dart). */
public class WalletHistoryAdapter extends ListAdapter<BuyerWallet, WalletHistoryAdapter.Holder> {

    public WalletHistoryAdapter() {
        super(new DiffUtil.ItemCallback<BuyerWallet>() {
            @Override
            public boolean areItemsTheSame(@NonNull BuyerWallet a, @NonNull BuyerWallet b) {
                return safe(a.id).equals(safe(b.id));
            }

            @Override
            public boolean areContentsTheSame(@NonNull BuyerWallet a, @NonNull BuyerWallet b) {
                return safe(a.id).equals(safe(b.id)) && a.amount == b.amount;
            }
        });
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemAccountWalletHistoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BuyerWallet item = getItem(position);
        ItemAccountWalletHistoryBinding b = holder.binding;
        int black = ContextCompat.getColor(b.getRoot().getContext(), R.color.account_text);
        int muted = ContextCompat.getColor(b.getRoot().getContext(), R.color.text_muted);
        b.number.setText((position + 1) + ".");
        b.type.setText(b.getRoot().getContext().getString(typeLabel(item.walletTransferType)).toUpperCase(Locale.ROOT));
        b.type.setTextColor(black);
        b.type.setTypeface(null, Typeface.BOLD);
        if (safe(item.description).length() >= 1) {
            b.remarks.setText(item.description);
            b.remarks.setTextColor(black);
            b.remarks.setTypeface(null, Typeface.NORMAL);
        } else {
            b.remarks.setText(R.string.account_wallet_without_description);
            b.remarks.setTextColor(muted);
            b.remarks.setTypeface(null, Typeface.BOLD_ITALIC);
        }
        b.date.setText("Pada " + date(item.createdAt));
        b.value.setText(Currency.formatRupiah(item.amount, 0));
        b.value.setTextColor(ContextCompat.getColor(b.getRoot().getContext(),
                item.amount >= 0 ? R.color.green : R.color.text_danger));
    }

    /** The label of a {@code wallet_transfer_type}. */
    static int typeLabel(int type) {
        switch (type) {
            case BuyerWallet.TYPE_PAYMENT:
                return R.string.account_wallet_type_payment;
            case BuyerWallet.TYPE_CANCELLATION_REFUND:
                return R.string.account_wallet_type_cancellation_refund;
            case BuyerWallet.TYPE_REVISION_REFUND:
                return R.string.account_wallet_type_revision_refund;
            case BuyerWallet.TYPE_PAYOUT:
                return R.string.account_wallet_type_payout;
            case BuyerWallet.TYPE_PAYOUT_REJECTED:
                return R.string.account_wallet_type_payout_rejected;
            default:
                return R.string.account_wallet_without_type;
        }
    }

    /** {@code created_at} (RFC 3339) as "d MMMM yyyy HH:mm" in Indonesian; as is when unreadable. */
    public static String date(String value) {
        if (value == null) {
            return "";
        }
        try {
            java.text.SimpleDateFormat in = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
            return new java.text.SimpleDateFormat("d MMMM yyyy HH:mm", new Locale("id", "ID"))
                    .format(in.parse(value.replaceFirst("\\.\\d+", "")));
        } catch (java.text.ParseException | IllegalArgumentException e) {
            return value;
        }
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemAccountWalletHistoryBinding binding;

        Holder(ItemAccountWalletHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
