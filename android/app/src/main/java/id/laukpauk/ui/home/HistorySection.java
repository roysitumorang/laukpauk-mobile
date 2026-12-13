package id.laukpauk.ui.home;

import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;

import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.home.HomeProduct;
import id.laukpauk.databinding.ViewHomeHistoryBinding;
import id.laukpauk.di.AppContainer;

/**
 * A history block of the home page ("Beli lagi", "Terakhir dilihat"): product tiles under a title, with an optional
 * action; the block shows only when it has products (so never while signed out).
 */
final class HistorySection {

    HistorySection(Fragment f, ViewHomeHistoryBinding b, @StringRes int title,
                   LiveData<Resource<List<HomeProduct>>> products,
                   @StringRes int action, @Nullable View.OnClickListener onAction) {
        AppContainer c = AppContainer.from(f.requireContext());
        ProductTileAdapter adapter = new ProductTileAdapter(c.homeRepository::getLowestPrice,
                ProductListener.navigating(f));
        b.productList.setAdapter(adapter);
        b.title.setText(title);
        if (onAction != null) {
            b.action.setText(action);
            b.action.setVisibility(View.VISIBLE);
            b.action.setOnClickListener(onAction);
        }
        products.observe(f.getViewLifecycleOwner(), res -> {
            if (res == null || res.isLoading()) {
                return;
            }
            boolean has = res.isSuccess() && res.data != null && !res.data.isEmpty();
            adapter.submitList(has ? res.data : null);
            b.getRoot().setVisibility(has ? View.VISIBLE : View.GONE);
        });
    }
}
