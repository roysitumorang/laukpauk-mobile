package id.laukpauk.ui.home;

import android.os.Bundle;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import id.laukpauk.R;
import id.laukpauk.data.model.home.HomeProduct;
import id.laukpauk.data.model.home.ProductCategory;
import id.laukpauk.data.model.home.Content;
import id.laukpauk.data.model.home.ContentItem;
import id.laukpauk.data.repository.HomeRepository;
import id.laukpauk.databinding.ViewHomeProductBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.ui.startup.MainRouter;

/** Navigation shared by the home page and the search screen. */
public final class HomeNav {
    private HomeNav() {}

    /** The "Produk" block (search screen). */
    public static void bindProductSection(Fragment f, ViewHomeProductBinding b, ProductSectionViewModel vm) {
        new ProductSection(f, b, vm);
    }

    /** The page with every product. */
    public static void openAllProducts(Fragment f) {
        NavHostFragment.findNavController(f).navigate(R.id.allProductsFragment);
    }

    /** productListFragment with the products as JSON text. */
    /**
     * Opens a category's products: loads them, then the product list, or a message when there are none or loading
     * failed. {@code done} runs once the answer is in (to let the screen open another category).
     */
    public static void openCategory(Fragment f, AppContainer c, ProductCategory category, Runnable done) {
        c.homeRepository.getProductInThisCategory(category.id, result -> {
            done.run();
            if (!f.isAdded()) {
                return;
            }
            if (result.data == null || result.data.isEmpty()) {
                Messages.snack(f, f.getString(result.isSuccess() ? R.string.home_category_empty
                        : R.string.home_category_failed));
                return;
            }
            String name = category.name == null ? "" : category.name.toUpperCase(Locale.getDefault());
            openProductList(f, f.getString(R.string.home_list_title),
                    f.getString(R.string.home_list_subtitle_category, name), result.data);
        });
    }

    public static void openProductList(Fragment f, String title, String subTitle, List<? extends HomeProduct> product) {
        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("subTitle", subTitle);
        args.putString("products", AppContainer.from(f.requireContext()).apiClient.toJson(product,
                com.squareup.moshi.Types.newParameterizedType(List.class, HomeProduct.class)));
        args.putBoolean("isReadyToShow", true);
        NavHostFragment.findNavController(f).navigate(R.id.productListFragment, args);
    }

    /** A section's "Lihat Semua": fetch every item, then the list screen. */
    public static void openContentAll(Fragment f, Content content) {
        HomeRepository home = AppContainer.from(f.requireContext()).homeRepository;
        home.getContentItems(content.id, result -> {
            if (!f.isAdded()) {
                return;
            }
            String name = content.divisionName == null ? "" : content.divisionName.toUpperCase(Locale.getDefault());
            List<ContentItem> items = result.data;
            if (items == null) {
                Toast.makeText(f.requireContext(), R.string.home_content_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            openProductList(f, name, f.getString(R.string.home_list_subtitle_content, name), items);
        });
    }

    /** A banner tap: the section's route with the banner's target as its ID. */
    public static void openBanner(Fragment f, Content content, ContentItem item) {
        if (content == null || item == null || content.route == null || item.choice == null) {
            return;
        }
        Map<String, String> args = new HashMap<>();
        args.put(MainRouter.ARG_ID, item.choice);
        MainRouter.route(NavHostFragment.findNavController(f), "/" + content.route, args);
    }
}
