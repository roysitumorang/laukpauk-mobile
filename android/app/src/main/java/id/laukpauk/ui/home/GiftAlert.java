package id.laukpauk.ui.home;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import id.laukpauk.R;
import id.laukpauk.data.model.gift.Gift;
import id.laukpauk.databinding.ItemGiftAlertBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.ui.common.Images;
import id.laukpauk.util.Currency;

/**
 * The home page's gift alert (legacy GiftAlert, HeaderModel.giftChecking): once per app launch, 3 s after the home
 * page shows, the gifts valid now as pages to swipe, closed with "Tutup". None when signed out, while gifts are off or
 * when there are none.
 */
final class GiftAlert {
    private static final long DELAY_MILLIS = 3000;
    /** The legacy "showAlertGift" preference, true at every launch: the alert shows once per launch. */
    private static boolean shown;

    private GiftAlert() {
    }

    static void maybeShow(Fragment fragment) {
        if (shown) {
            return;
        }
        shown = true;
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!fragment.isAdded()) {
                return;
            }
            AppContainer.from(fragment.requireContext()).giftRepository.getGifts(result -> {
                if (!fragment.isAdded() || !result.isSuccess() || result.data == null || result.data.isEmpty()) {
                    return;
                }
                show(fragment, result.data);
            });
        }, DELAY_MILLIS);
    }

    private static void show(Fragment fragment, List<Gift> gifts) {
        ViewPager2 pager = new ViewPager2(fragment.requireContext());
        int height = Math.round(fragment.getResources().getDisplayMetrics().density * 300);
        pager.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
        pager.setAdapter(new Adapter(gifts));
        new MaterialAlertDialogBuilder(fragment.requireContext())
                .setTitle(gifts.size() > 1 ? fragment.getString(R.string.home_gift_alert_title_many, gifts.size())
                        : fragment.getString(R.string.home_gift_alert_title))
                .setView(pager)
                .setPositiveButton(R.string.home_gift_alert_close, null)
                .show();
    }

    private static final class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        private final List<Gift> gifts;

        Adapter(List<Gift> gifts) {
            this.gifts = gifts;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemGiftAlertBinding b = ItemGiftAlertBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            b.getRoot().setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            return new Holder(b);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Gift g = gifts.get(position);
            h.b.name.setText(g.name);
            h.b.description.setText(g.description);
            h.b.description.setVisibility(g.description == null || g.description.isEmpty() ? View.GONE : View.VISIBLE);
            h.b.minimum.setText(h.b.getRoot().getContext().getString(R.string.home_gift_alert_minimum,
                    Currency.formatRupiah(g.minimumPurchase, 0)));
            if (g.photo != null && !g.photo.isEmpty()) {
                Images.url(h.b.photo, g.photo);
            } else {
                h.b.photo.setImageResource(R.drawable.ic_gift);
            }
        }

        @Override
        public int getItemCount() {
            return gifts.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final ItemGiftAlertBinding b;

            Holder(ItemGiftAlertBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }
}
