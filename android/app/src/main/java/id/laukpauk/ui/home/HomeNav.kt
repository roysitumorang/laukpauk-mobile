package id.laukpauk.ui.home

import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.squareup.moshi.Types
import id.laukpauk.R
import id.laukpauk.data.model.home.Content
import id.laukpauk.data.model.home.ContentItem
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.home.ProductCategory
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.startup.MainRouter
import java.util.Locale

/** Navigation shared by the home page, the category list and the search screen. */
object HomeNav {

    /** True while a category's products load (a second tap waits). */
    private var isOpeningCategory = false

    /** The page with every product. */
    fun openAllProducts(fragment: Fragment) = fragment.findNavController().navigate(R.id.allProductsFragment)

    /**
     * Opens a category's products: loads them, then the product list, or a message when there are none or loading
     * failed.
     */
    fun openCategory(fragment: Fragment, category: ProductCategory) {
        if (isOpeningCategory) {
            return
        }
        isOpeningCategory = true
        AppContainer.from(fragment.requireContext()).homeRepository.getProductInThisCategory(category.id) { result ->
            isOpeningCategory = false
            val products = result.data
            if (!fragment.isAdded) {
                return@getProductInThisCategory
            }
            if (products.isNullOrEmpty()) {
                val message = if (result.isSuccess) R.string.home_category_empty else R.string.home_category_failed
                Messages.snack(fragment, fragment.getString(message))
                return@getProductInThisCategory
            }
            openProductList(fragment, fragment.getString(R.string.home_list_title), products)
        }
    }

    /** A section's "Lihat Semua": fetch every item, then the list screen. */
    fun openSection(fragment: Fragment, section: Content) {
        AppContainer.from(fragment.requireContext()).homeRepository.getContentItems(section.id) { result ->
            val items = result.data
            if (!fragment.isAdded) {
                return@getContentItems
            }
            if (items == null) {
                Toast.makeText(fragment.requireContext(), R.string.home_content_empty, Toast.LENGTH_SHORT).show()
                return@getContentItems
            }
            openProductList(fragment, section.divisionName.orEmpty().uppercase(Locale.getDefault()), items)
        }
    }

    /** `productListFragment` with the products as JSON text. */
    private fun openProductList(fragment: Fragment, title: String, products: List<HomeProduct>) {
        val api = AppContainer.from(fragment.requireContext()).apiClient
        val args = Bundle().apply {
            putString("title", title)
            putString("products", api.toJson(products, PRODUCTS))
        }
        fragment.findNavController().navigate(R.id.productListFragment, args)
    }

    /** A banner tap: the section's route with the banner's target as its ID. */
    fun openBanner(fragment: Fragment, section: Content, banner: ContentItem) {
        val route = section.route ?: return
        val target = banner.choice ?: return
        MainRouter.route(fragment.findNavController(), "/$route", mapOf(MainRouter.ARG_ID to target))
    }

    /** The type of the `products` argument of the product list. */
    internal val PRODUCTS = Types.newParameterizedType(List::class.java, HomeProduct::class.java)
}
