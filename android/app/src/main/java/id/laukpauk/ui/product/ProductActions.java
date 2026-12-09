package id.laukpauk.ui.product;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import android.os.Bundle;

import id.laukpauk.R;
import id.laukpauk.di.AppContainer;

/**
 * "Beli" buttons shared by every product list (legacy ProdukModel.showSatuanProduk):
 * the unit-picker bottom sheet (ShowProductUnit),
 * which adds to the cart.
 */
public final class ProductActions {
    private ProductActions() {}

    /** Opens the product detail ({@code GET buyer/products/:id}), which shows packs (paket) too. */
    public static void open(Fragment fragment, String productId) {
        Bundle args = new Bundle();
        args.putString("idProduk", productId);
        NavHostFragment.findNavController(fragment).navigate(R.id.productDetailFragment, args);
    }

    /** Guards against opening two sheets while a request is running. */
    private static boolean busy;

    /** A unit product (productType "satuan"/nonpaket). */
    public static void buy(Fragment fragment, String productId, @Nullable String productName) {
        buy(fragment, productId, productName, null);
    }

    /** Same, for a product bought through a promo item ({@code idPromo} sent to saveCart). */
    public static void buy(Fragment fragment, String productId, @Nullable String productName, @Nullable String idPromo) {
        if (!fragment.isAdded() || busy) {
            return;
        }
        busy = true;
        AppContainer c = AppContainer.from(fragment.requireContext());
        c.productRepository.loadUnitSheetData(productId, result -> {
            busy = false;
            if (fragment.isAdded() && result.isSuccess() && result.data != null) {
                ShowProductUnit.show(fragment, productId, result.data, idPromo);
            }
        });
    }
}
