package id.laukpauk.data.repository

import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.home.Banner
import id.laukpauk.data.model.home.Content
import id.laukpauk.data.model.home.ContentItem
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.home.HomeResponses
import id.laukpauk.data.model.home.LowestPrice
import id.laukpauk.data.model.home.ProductCategory
import id.laukpauk.data.model.home.WalletInfo
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.model.product.ProductResponses
import id.laukpauk.data.remote.HomeApi
import id.laukpauk.data.remote.ProductApi
import id.laukpauk.data.remote.UserApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import retrofit2.Response

/**
 * Data of the home page and the screens built from the same blocks (product list, category list, konten blocks,
 * product tiles with their lowest price). A failed request is reported as an ERROR resource; screens show it like an
 * empty list.
 */
class HomeRepository(deps: RepositoryDeps, private val vouchers: VoucherRepository) : BaseRepository(deps) {

    private val api: HomeApi = api(HomeApi::class.java)
    private val productApi: ProductApi = api(ProductApi::class.java)
    private val userApi: UserApi = api(UserApi::class.java)

    /** productId -> lowest price ([NO_PRICE] when the product has none). Cleared by pull-to-refresh. */
    private val priceCache = HashMap<String?, LowestPrice>()

    /** True when a session token is stored. */
    val isLoggedIn: Boolean
        get() = authToken().isNotEmpty()

    /** Hero banners from `GET buyer/banners`, without the ones marked `visible: false`. */
    suspend fun getBanner(): Resource<List<Banner>> =
        load({ api.getBanner() }) { body -> body?.data.orEmpty().filterNotNull().filter { it.visible != false } }

    /** Dompet, voucher count and poin of the signed-in user (ERROR-free: a failed part counts as 0). */
    suspend fun getWallet(): Resource<WalletInfo> = coroutineScope {
        // wallet and points: one GET buyer/users/me
        val user = async { load({ userApi.me() }) { it?.data }.data }
        // voucher count: the vouchers usable for the cart grand total
        val voucherCount = vouchers.countForCart().data?.toInt() ?: 0
        val me = user.await()
        Resource.success(WalletInfo(me?.walletOrZero() ?: 0L, voucherCount, me?.pointsOrZero() ?: 0L))
    }

    /**
     * The first products of `GET buyer/products` ([ProductRepository.DEFAULT_LIMIT] of them). Their
     * `lowest_selling_price` goes into the price cache, so the tiles need no price request.
     */
    suspend fun getProduct(): Resource<List<HomeProduct>> =
        load({ productApi.buyerProducts(ProductRepository.DEFAULT_LIMIT, null) }) { tiles(ProductRepository.page(it)) }

    /** "Terakhir dilihat" of the signed-in buyer (empty when signed out): tiles priced like [getProduct]. */
    suspend fun getRecentlyViewed(): Resource<List<HomeProduct>> =
        signedInTiles { productApi.recentlyViewed(ProductRepository.DEFAULT_LIMIT) }

    /** "Beli lagi" of the signed-in buyer (empty when signed out). */
    suspend fun getBuyAgain(): Resource<List<HomeProduct>> =
        signedInTiles { productApi.buyAgain(ProductRepository.DEFAULT_LIMIT) }

    /** "Untuk Anda" of the signed-in buyer (empty when signed out). */
    suspend fun getForYou(): Resource<List<HomeProduct>> =
        signedInTiles { productApi.forYou(ProductRepository.DEFAULT_LIMIT) }

    private suspend fun signedInTiles(
        call: suspend () -> Response<ProductResponses.BuyerProducts>,
    ): Resource<List<HomeProduct>> =
        if (isLoggedIn) load(call) { tiles(ProductRepository.page(it)) } else Resource.success(emptyList())

    /** Forgets "Terakhir dilihat". */
    suspend fun clearRecentlyViewed(): Resource<Unit> = send({ productApi.clearRecentlyViewed() }) { }

    /** Tiles of a product list, their prices put in the price cache. */
    private fun tiles(page: Paged<BuyerProduct>): List<HomeProduct> = page.items.map {
        cachePrice(it)
        it.toHomeProduct()
    }

    private fun cachePrice(product: BuyerProduct) {
        priceCache[product.id] = product.tilePrice() ?: NO_PRICE
    }

    /** Products' `lowest_selling_price` go into the price cache, so their tiles need no price request. */
    private fun cachePrices(section: HomeResponses.ContentData) {
        section.items.orEmpty().forEach { item -> item?.product?.let { cachePrice(it) } }
    }

    /**
     * A screen's visible sections with their items, in one request; [limit] items per section (null = as many as the
     * API gives, [CONTENT_MAX_ITEMS]).
     */
    suspend fun getContents(screen: Int, limit: Int?): Resource<List<Content>> =
        load({ api.getContents(screen, limit ?: CONTENT_MAX_ITEMS) }) { body ->
            body?.data.orEmpty().filterNotNull().map {
                cachePrices(it)
                it.toContent()
            }
        }

    /** All the items of a section ("Lihat Semua"). */
    suspend fun getContentItems(contentId: String?): Resource<List<ContentItem>> =
        load({ api.getContent(contentId.orEmpty()) }) { body ->
            body?.data?.let {
                cachePrices(it)
                it.toContent().items
            } ?: emptyList()
        }

    /** Every active product category: the pages of `GET buyer/product_categories`, followed to the last. */
    suspend fun getProductCategory(): Resource<List<ProductCategory>> = allPages { next ->
        load({ if (next == null) api.getProductCategories(ALL_LIMIT) else api.getProductCategoriesPage(next) }) {
            Paged(it?.data?.rows.orEmpty().filterNotNull(), it?.data?.links?.next)
        }
    }

    /**
     * Every product of a category, ordered by [sortBy] (`sort_by`, null = relevance): the pages of
     * `GET buyer/products?product_category_id=`, followed to the last. Their `lowest_selling_price` goes into the price cache, so the tiles need no price request.
     */
    suspend fun getProductInThisCategory(
        productCategoryId: String?,
        sortBy: String? = null,
    ): Resource<List<HomeProduct>> = allPages { next ->
        load({
            if (next == null) {
                productApi.buyerProductsInCategory(ALL_LIMIT, productCategoryId.orEmpty(), sortBy)
            } else {
                productApi.buyerProductsPage(next)
            }
        }) { body -> ProductRepository.page(body).let { Paged(tiles(it), it.next) } }
    }

    /** The rows of every page; ERROR when one fails. An empty page is the last. */
    private suspend fun <T> allPages(load: suspend (next: String?) -> Resource<Paged<T>>): Resource<List<T>> {
        val all = mutableListOf<T>()
        var next: String? = null
        do {
            val answer = load(next)
            val page = answer.data ?: return Resource.error(answer.message, answer.code)
            all += page.items
            next = page.next.takeIf { page.items.isNotEmpty() }
        } while (next != null)
        return Resource.success(all)
    }

    /**
     * Lowest unit price of a product for its tile (`lowest_selling_price` of `GET buyer/products/:id`). The result is
     * null when the product has no price. Answers from a memory cache when possible; tiles from `GET buyer/products`
     * are cached already.
     */
    suspend fun getLowestPrice(productId: String?): Resource<LowestPrice> {
        val cached = priceCache[productId]
        if (cached != null) {
            return Resource.success(cached.takeIf { it !== NO_PRICE })
        }
        return load({ productApi.buyerProduct(productId.orEmpty()) }) { body ->
            body?.data?.tilePrice().also { priceCache[productId] = it ?: NO_PRICE }
        }
    }

    /** Forget cached prices (pull-to-refresh). */
    fun clearPriceCache() {
        priceCache.clear()
    }

    companion object {
        /** `screen` of the home screen's sections. */
        const val SCREEN_HOME = 0

        /** `screen` of the search screen's sections. */
        const val SCREEN_SEARCH = 1

        /** Items per section that `GET buyer/contents` returns at most. */
        const val CONTENT_MAX_ITEMS = 100

        /** Rows per page when a screen needs every category or every product of a category. */
        private const val ALL_LIMIT = 100

        private val NO_PRICE = LowestPrice()
    }
}
