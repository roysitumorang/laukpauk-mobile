package id.laukpauk.ui.home

import com.squareup.moshi.Types
import id.laukpauk.R
import id.laukpauk.data.model.home.Content
import id.laukpauk.data.model.home.ContentItem
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.home.ProductCategory
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.nav.openWith
import id.laukpauk.ui.startup.MainRouter
import java.util.Locale
import kotlinx.coroutines.launch

// Navigation shared by the home page, the category list and the search screen.

/** True while a category's products load (a second tap waits). */
private var isOpeningCategory = false

/** Opens a category's products: loads them, then the product list, or a message when there are none or loading failed. */
internal fun ScreenHost.openCategory(category: ProductCategory) {
    if (isOpeningCategory) {
        return
    }
    isOpeningCategory = true
    scope.launch {
        val result = try {
            container.homeRepository.getProductInThisCategory(category.id)
        } finally {
            isOpeningCategory = false
        }
        val products = result.data
        when {
            !isShown -> Unit
            !products.isNullOrEmpty() -> openProductList(category.name.orEmpty(), products, category.id)
            result.isSuccess -> snack(getString(R.string.home_category_empty))
            else -> snack(getString(R.string.home_category_failed))
        }
    }
}

/** A section's "Lihat Semua": fetch every item, then the list screen. */
internal fun ScreenHost.openSection(section: Content) {
    scope.launch {
        val items = container.homeRepository.getContentItems(section.id).data
        when {
            !isShown -> Unit
            items == null -> toast(R.string.home_content_empty)
            else -> openProductList(section.divisionName.orEmpty().uppercase(Locale.getDefault()), items)
        }
    }
}

private fun ScreenHost.openProductList(title: String, products: List<HomeProduct>, categoryId: String? = null) =
    nav.openWith(container.apiClient.toJson(products, PRODUCTS), Screen.ProductList(title, categoryId))

/** A banner tap: the section's route with the banner's target as its ID. */
internal fun ScreenHost.openBanner(section: Content, banner: ContentItem) {
    val route = section.route ?: return
    val target = banner.choice ?: return
    MainRouter.route(nav, "/$route", mapOf(MainRouter.ARG_ID to target))
}

/** What the product list is opened with. */
internal val PRODUCTS = Types.newParameterizedType(List::class.java, HomeProduct::class.java)
