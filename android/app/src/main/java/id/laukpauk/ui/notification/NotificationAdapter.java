package id.laukpauk.ui.notification;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;

import id.laukpauk.R;
import id.laukpauk.data.model.notification.BuyerNotification;
import id.laukpauk.databinding.ItemNotificationInfoBinding;
import id.laukpauk.ui.account.WalletHistoryAdapter;
import id.laukpauk.ui.common.Images;

/** Rows of the buyer's notifications: picture, subject, the start of the body and the time; unread ones tinted. */
public class NotificationAdapter extends ListAdapter<BuyerNotification, NotificationAdapter.Holder> {

    public interface OnClick {
        void onClick(BuyerNotification item);
    }

    private final OnClick onClick;

    public NotificationAdapter(OnClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemNotificationInfoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BuyerNotification n = getItem(position);
        ItemNotificationInfoBinding b = holder.binding;
        // unread: light green row, semibold dark title; read: white row
        b.getRoot().setBackgroundResource(n.isRead() ? R.drawable.bg_list_row : R.drawable.bg_list_row_unread);
        b.heading.setText(n.subject == null ? "" : n.subject);
        b.heading.setTypeface(ResourcesCompat.getFont(b.getRoot().getContext(),
                n.isRead() ? R.font.poppins_medium : R.font.poppins_semibold));
        b.heading.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), R.color.ink));
        String body = n.body == null ? "" : n.body;
        b.message.setText(body.length() >= 75 ? body.substring(0, 75) + ".." : body);
        b.date.setText(WalletHistoryAdapter.date(n.createdAt));
        if (n.photo != null && !n.photo.isEmpty()) {
            Images.smallCircle(b.photo, n.photo);
        } else {
            b.photo.setImageResource(R.drawable.laukpauk_icon);
        }
        b.getRoot().setOnClickListener(v -> onClick.onClick(n));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemNotificationInfoBinding binding;

        Holder(ItemNotificationInfoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<BuyerNotification> DIFF = new DiffUtil.ItemCallback<BuyerNotification>() {
        @Override
        public boolean areItemsTheSame(@NonNull BuyerNotification a, @NonNull BuyerNotification b) {
            return Objects.equals(a.id, b.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull BuyerNotification a, @NonNull BuyerNotification b) {
            return a.isRead() == b.isRead() && Objects.equals(a.subject, b.subject) && Objects.equals(a.body, b.body)
                    && Objects.equals(a.photo, b.photo) && Objects.equals(a.createdAt, b.createdAt);
        }
    };
}
