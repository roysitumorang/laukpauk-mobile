package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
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
import retrofit2.Call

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
    fun getBanner(): LiveData<Resource<List<Banner>>> =
        load(api.getBanner()) { body -> body?.data.orEmpty().filterNotNull().filter { it.visible != false } }

    /** Dompet, voucher count and poin of the signed-in user (ERROR-free: a failed part counts as 0). */
    fun getWallet(): LiveData<Resource<WalletInfo>> {
        val live = MutableLiveData<Resource<WalletInfo>>(Resource.loading())
        var wallet = 0L
        var points = 0L
        var voucherCount = 0
        var pending = 2
        fun done() {
            if (--pending == 0) {
                live.value = Resource.success(WalletInfo(wallet, voucherCount, points))
            }
        }
        // wallet and points: one GET buyer/users/me
        enqueue(userApi.me(), { it?.data }) { r ->
            wallet = r.data?.walletOrZero() ?: 0L
            points = r.data?.pointsOrZero() ?: 0L
            done()
        }
        // voucher count: the vouchers usable for the cart grand total
        vouchers.countForCart { r ->
            voucherCount = r.data?.toInt() ?: 0
            done()
        }
        return live
    }

    /**
     * The first products of `GET buyer/products` ([ProductRepository.DEFAULT_LIMIT] of them). Their
     * `lowest_selling_price` goes into the price cache, so the tiles need no price request.
     */
    fun getProduct(): LiveData<Resource<List<HomeProduct>>> =
        load(productApi.buyerProducts(ProductRepository.DEFAULT_LIMIT, null)) { tiles(ProductRepository.page(it)) }

    /** "Terakhir dilihat" of the signed-in buyer (empty when signed out): tiles priced like [getProduct]. */
    fun getRecentlyViewed(): LiveData<Resource<List<HomeProduct>>> =
        signedInTiles { productApi.recentlyViewed(ProductRepository.DEFAULT_LIMIT) }

    /** "Beli lagi" of the signed-in buyer (empty when signed out). */
    fun getBuyAgain(): LiveData<Resource<List<HomeProduct>>> =
        signedInTiles { productApi.buyAgain(ProductRepository.DEFAULT_LIMIT) }

    /** "Untuk Anda" of the signed-in buyer (empty when signed out). */
    fun getForYou(): LiveData<Resource<List<HomeProduct>>> =
        signedInTiles { productApi.forYou(ProductRepository.DEFAULT_LIMIT) }

    private fun signedInTiles(call: () -> Call<ProductResponses.BuyerProducts>): LiveData<Resource<List<HomeProduct>>> {
        if (!isLoggedIn) {
            return MutableLiveData(Resource.success(emptyList()))
        }
        return load(call()) { tiles(ProductRepository.page(it)) }
    }

    /** Forgets "Terakhir dilihat". */
    fun clearRecentlyViewed(callback: ResultCallback<Void>) {
        enqueue(productApi.clearRecentlyViewed(), { null }, callback)
    }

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
    fun getContents(screen: Int, limit: Int?): LiveData<Resource<List<Content>>> =
        load(api.getContents(screen, limit ?: CONTENT_MAX_ITEMS)) { body ->
            body?.data.orEmpty().filterNotNull().map {
                cachePrices(it)
                it.toContent()
            }
        }

    /** All the items of a section ("Lihat Semua"). */
    fun getContentItems(contentId: String?, callback: ResultCallback<List<ContentItem>>) {
        enqueue(api.getContent(contentId.orEmpty()), { body ->
            body?.data?.let {
                cachePrices(it)
                it.toContent().items
            } ?: emptyList()
        }, callback)
    }

    /** Every active product category: the pages of `GET buyer/product_categories`, followed to the last. */
    fun getProductCategory(): LiveData<Resource<List<ProductCategory>>> {
        val live = MutableLiveData<Resource<List<ProductCategory>>>(Resource.loading())
        val all = ArrayList<ProductCategory>()
        enqueue(api.getProductCategories(ALL_LIMIT), { it?.data }) { categoryPage(it, all, live) }
        return live
    }

    private fun categoryPage(
        r: Resource<HomeResponses.CategoryPage>,
        all: MutableList<ProductCategory>,
        live: MutableLiveData<Resource<List<ProductCategory>>>,
    ) {
        if (!r.isSuccess) {
            live.value = Resource.error(r.message, r.code)
            return
        }
        val rows = r.data?.rows.orEmpty()
        all += rows.filterNotNull()
        val next = r.data?.links?.next
        if (next.isNullOrBlank() || rows.isEmpty()) {
            live.value = Resource.success(all)
            return
        }
        enqueue(api.getProductCategoriesPage(next), { it?.data }) { categoryPage(it, all, live) }
    }

    /**
     * Every product of a category: the pages of `GET buyer/products?product_category_id=`, followed to the last. Their
     * `lowest_selling_price` goes into the price cache, so the tiles need no price request.
     */
    fun getProductInThisCategory(productCategoryId: String?, callback: ResultCallback<List<HomeProduct>>) {
        val first = productApi.buyerProductsInCategory(ALL_LIMIT, productCategoryId.orEmpty())
        enqueue(first, { ProductRepository.page(it) }) { categoryProducts(it, ArrayList(), callback) }
    }

    private fun categoryProducts(
        r: Resource<Paged<BuyerProduct>>,
        all: MutableList<HomeProduct>,
        callback: ResultCallback<List<HomeProduct>>,
    ) {
        val page = r.data
        if (!r.isSuccess || page == null) {
            callback.onResult(Resource.error(r.message, r.code))
            return
        }
        all += tiles(page)
        val next = page.next
        if (next == null || page.items.isEmpty()) {
            callback.onResult(Resource.success(all))
            return
        }
        enqueue(productApi.buyerProductsPage(next), { ProductRepository.page(it) }) {
            categoryProducts(it, all, callback)
        }
    }

    /**
     * Lowest unit price of a product for its tile (`lowest_selling_price` of `GET buyer/products/:id`). The result is
     * null when the product has no price. Answers from a memory cache when possible; tiles from `GET buyer/products`
     * are cached already.
     */
    fun getLowestPrice(productId: String?, callback: ResultCallback<LowestPrice>) {
        val cached = priceCache[productId]
        if (cached != null) {
            callback.onResult(Resource.success(cached.takeIf { it !== NO_PRICE }))
            return
        }
        enqueue(productApi.buyerProduct(productId.orEmpty()), { body ->
            val price = body?.data?.tilePrice()
            priceCache[productId] = price ?: NO_PRICE
            price
        }, callback)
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
