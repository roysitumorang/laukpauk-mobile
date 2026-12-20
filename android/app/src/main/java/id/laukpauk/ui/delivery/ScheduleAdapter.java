package id.laukpauk.ui.delivery;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import id.laukpauk.R;
import id.laukpauk.data.model.delivery.DeliverySchedule;
import id.laukpauk.databinding.ItemDeliveryScheduleBinding;

/** The schedule tiles of the "Jadwal Delivery" dialog. */
public class ScheduleAdapter extends ListAdapter<DeliverySchedule, ScheduleAdapter.Holder> {

    public interface OnSelect {
        void onSelect(DeliverySchedule schedule);
    }

    private final OnSelect onSelect;
    private String selectedKey = "";

    public ScheduleAdapter(OnSelect onSelect) {
        super(new DiffUtil.ItemCallback<DeliverySchedule>() {
            @Override
            public boolean areItemsTheSame(@NonNull DeliverySchedule a, @NonNull DeliverySchedule b) {
                return a.readable().equals(b.readable());
            }

            @Override
            public boolean areContentsTheSame(@NonNull DeliverySchedule a, @NonNull DeliverySchedule b) {
                return a.raw.equals(b.raw);
            }
        });
        this.onSelect = onSelect;
    }

    /** Redraws only the rows that were or become selected. */
    public void setSelected(DeliverySchedule j) {
        String old = selectedKey;
        selectedKey = j == null ? "" : j.readable();
        List<DeliverySchedule> items = getCurrentList();
        for (int i = 0; i < items.size(); i++) {
            String key = items.get(i).readable();
            if (key.equals(old) != key.equals(selectedKey)) {
                notifyItemChanged(i);
            }
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemDeliveryScheduleBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        DeliverySchedule j = getItem(position);
        ItemDeliveryScheduleBinding b = h.b;
        android.content.Context c = b.getRoot().getContext();
        boolean selected = selectedKey.equals(j.readable());
        boolean disabled = !j.isSelectable();
        int textColor = ContextCompat.getColor(c, disabled ? R.color.text_muted
                : selected ? R.color.nearly_white : R.color.brand_dark);
        b.card.setCardBackgroundColor(ContextCompat.getColor(c, disabled ? R.color.text_light_muted
                : selected ? R.color.brand_dark : R.color.nearly_white));
        b.card.setStrokeColor(ContextCompat.getColor(c, disabled ? R.color.text_light_muted : R.color.brand_dark));
        b.day.setText(j.day);
        b.session.setText(c.getString(R.string.delivery_delivery_schedule, j.session));
        b.hour.setText(c.getString(R.string.delivery_schedule_hour, j.timeRange));
        b.day.setTextColor(textColor);
        b.session.setTextColor(textColor);
        b.hour.setTextColor(textColor);
        b.full.setVisibility(j.isFull ? android.view.View.VISIBLE : android.view.View.GONE);
        b.open.setText(j.isOpened ? R.string.delivery_open : R.string.delivery_full);
        b.open.setTextColor(ContextCompat.getColor(c, j.isOpened ? R.color.text_success : R.color.text_danger));
        b.card.setOnClickListener(v -> {
            if (j.isSelectable()) {
                onSelect.onSelect(j);
            }
        });
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemDeliveryScheduleBinding b;

        Holder(ItemDeliveryScheduleBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
