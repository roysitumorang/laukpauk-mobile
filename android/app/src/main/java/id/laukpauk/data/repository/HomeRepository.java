package id.laukpauk.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import id.laukpauk.data.Paged;
import id.laukpauk.data.Resource;
import id.laukpauk.data.model.account.AccountResponses;
import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.model.home.Banner;
import id.laukpauk.data.model.home.HomeProduct;
import id.laukpauk.data.model.home.HomeResponses;
import id.laukpauk.data.model.product.BuyerProduct;
import id.laukpauk.data.model.product.ProductResponses;
import id.laukpauk.data.model.home.ProductCategory;
import id.laukpauk.data.model.home.Content;
import id.laukpauk.data.model.home.ContentItem;
import id.laukpauk.data.model.home.LowestPrice;
import id.laukpauk.data.model.home.WalletInfo;
import id.laukpauk.data.remote.HomeApi;
import id.laukpauk.data.remote.ProductApi;
import id.laukpauk.data.remote.UserApi;

/**
 * Data of the home page and the screens built from the same blocks (product list, category list, konten blocks,
 * product tiles with their lowest price): legacy HomepageModel, BannerModel, KontenModel, KategoriProdukModel.
 * A failed request is reported as an ERROR resource; screens show it like an
 * empty list (the legacy models returned empty arrays on failure).
 */
public class HomeRepository extends BaseRepository {

    /** {@code screen} of the home screen's sections. */
    public static final int SCREEN_HOME = 0;
    /** {@code screen} of the search screen's sections. */
    public static final int SCREEN_SEARCH = 1;
    /** Items per section that {@code GET buyer/contents} returns at most. */
    public static final int CONTENT_MAX_ITEMS = 100;

    private final HomeApi api;
    private final ProductApi productApi;
    private final UserApi userApi;
    private final VoucherRepository vouchers;
    private final DeliveryRepository delivery;
    /** productId -> lowest price (a NO_PRICE marker when the product has none). Cleared by pull-to-refresh. */
    private final Map<String, LowestPrice> priceCache = new HashMap<>();
    private static final LowestPrice NO_PRICE = new LowestPrice();

    public HomeRepository(RepositoryDeps deps, DeliveryRepository delivery, VoucherRepository vouchers) {
        super(deps);
        this.api = api(HomeApi.class);
        this.productApi = api(ProductApi.class);
        this.userApi = api(UserApi.class);
        this.vouchers = vouchers;
        this.delivery = delivery;
    }

    /** True when a session token is stored (legacy authModel.isLogin()). */
    public boolean isLoggedIn() {
        return !authToken().isEmpty();
    }

    /** Hero banners from {@code GET buyer/banners}, without the ones marked {@code visible: false}. */
    public LiveData<Resource<List<Banner>>> getBanner() {
        return load(api.getBanner(), (HomeResponses.Banners body) -> {
            List<Banner> all = nonNull(body == null ? null : body.data);
            List<Banner> shown = new ArrayList<>();
            for (Banner b : all) {
                if (b != null && !Boolean.FALSE.equals(b.visible)) {
                    shown.add(b);
                }
            }
            return shown;
        });
    }


    /** Dompet, voucher count and poin of the signed-in user (ERROR-free: a failed part counts as 0). */
    public LiveData<Resource<WalletInfo>> getWallet() {
        MutableLiveData<Resource<WalletInfo>> live = new MutableLiveData<>(Resource.loading());
        final long[] wallet = new long[1];
        final int[] voucher = new int[1];
        final long[] points = new long[1];
        final int[] pending = {2};
        ResultCallback<Long> done = r -> {
            if (--pending[0] == 0) {
                live.setValue(Resource.success(new WalletInfo(wallet[0], voucher[0], points[0])));
            }
        };
        // wallet and points: one GET buyer/users/me
        enqueue(userApi.me(), (AccountResponses.Me body) -> {
            UserDetail user = UserRepository.me(body);
            points[0] = user == null ? 0L : user.pointsOrZero();
            return wallet[0] = user == null ? 0L : user.walletOrZero();
        }, done);
        // voucher count: the vouchers usable for the cart grand total
        vouchers.countForCart(r -> {
            voucher[0] = r.isSuccess() && r.data != null ? r.data.intValue() : 0;
            done.onResult(r);
        });
        return live;
    }

    /**
     * The first products of {@code GET buyer/products} ({@link ProductRepository#DEFAULT_LIMIT} of them). Their
     * {@code lowest_selling_price} goes into the price cache, so the tiles need no price request.
     */
    public LiveData<Resource<List<HomeProduct>>> getProduct() {
        return load(productApi.buyerProducts(ProductRepository.DEFAULT_LIMIT, null), (ProductResponses.BuyerProducts body) -> {
            List<HomeProduct> list = new ArrayList<>();
            for (BuyerProduct p : ProductRepository.page(body).items) {
                LowestPrice price = p.tilePrice();
                priceCache.put(p.id, price == null ? NO_PRICE : price);
                list.add(p.toHomeProduct());
            }
            return list;
        });
    }

    /** "Terakhir dilihat" of the signed-in buyer (empty when signed out): tiles priced like {@link #getProduct()}. */
    public LiveData<Resource<List<HomeProduct>>> getRecentlyViewed() {
        if (!isLoggedIn()) {
            return new MutableLiveData<>(Resource.success(new ArrayList<>()));
        }
        return load(productApi.recentlyViewed(ProductRepository.DEFAULT_LIMIT), this::tiles);
    }

    /** "Beli lagi" of the signed-in buyer (empty when signed out). */
    public LiveData<Resource<List<HomeProduct>>> getBuyAgain() {
        if (!isLoggedIn()) {
            return new MutableLiveData<>(Resource.success(new ArrayList<>()));
        }
        return load(productApi.buyAgain(ProductRepository.DEFAULT_LIMIT), this::tiles);
    }

    /** "Untuk Anda" of the signed-in buyer (empty when signed out). */
    public LiveData<Resource<List<HomeProduct>>> getForYou() {
        if (!isLoggedIn()) {
            return new MutableLiveData<>(Resource.success(new ArrayList<>()));
        }
        return load(productApi.forYou(ProductRepository.DEFAULT_LIMIT), this::tiles);
    }

    /** Forgets "Terakhir dilihat". */
    public void clearRecentlyViewed(ResultCallback<Void> callback) {
        enqueue(productApi.clearRecentlyViewed(), body -> null, callback);
    }

    /** Tiles of a product list, their prices put in the price cache. */
    private List<HomeProduct> tiles(@Nullable ProductResponses.BuyerProducts body) {
        List<HomeProduct> list = new ArrayList<>();
        for (BuyerProduct p : ProductRepository.page(body).items) {
            LowestPrice price = p.tilePrice();
            priceCache.put(p.id, price == null ? NO_PRICE : price);
            list.add(p.toHomeProduct());
        }
        return list;
    }

    /**
     * A screen's visible sections with their items, in one request; {@code limit} items per section (null = as many
     * as the API gives, {@link #CONTENT_MAX_ITEMS}).
     */
    public LiveData<Resource<List<Content>>> getContents(int screen, @Nullable Integer limit) {
        return load(api.getContents(screen, limit == null ? CONTENT_MAX_ITEMS : limit), body -> {
            List<Content> list = new ArrayList<>();
            for (HomeResponses.ContentData d : nonNull(body == null ? null : body.data)) {
                cachePrices(d);
                list.add(d.toContent());
            }
            return list;
        });
    }

    /** Products' {@code lowest_selling_price} go into the price cache, so their tiles need no price request. */
    private void cachePrices(HomeResponses.ContentData d) {
        if (d.items == null) {
            return;
        }
        for (HomeResponses.ContentItemData item : d.items) {
            if (item.product != null) {
                LowestPrice price = item.product.tilePrice();
                priceCache.put(item.product.id, price == null ? NO_PRICE : price);
            }
        }
    }

    /** All the items of a section ("Lihat Semua"). */
    public void getContentItems(String contentId, ResultCallback<List<ContentItem>> callback) {
        enqueue(api.getContent(contentId),
                body -> {
                    if (body == null || body.data == null) {
                        return new ArrayList<ContentItem>();
                    }
                    cachePrices(body.data);
                    return body.data.toContent().items;
                },
                callback);
    }

    /** Rows per page when a screen needs every category or every product of a category. */
    private static final int ALL_LIMIT = 100;

    /** Every active product category: the pages of {@code GET buyer/product_categories}, followed to the last. */
    public LiveData<Resource<List<ProductCategory>>> getProductCategory() {
        MutableLiveData<Resource<List<ProductCategory>>> live = new MutableLiveData<>(Resource.loading());
        List<ProductCategory> all = new ArrayList<>();
        enqueue(api.getProductCategories(ALL_LIMIT), body -> body,
                r -> categoryPage(r, all, live));
        return live;
    }

    private void categoryPage(Resource<HomeResponses.CategoryList> r, List<ProductCategory> all,
                              MutableLiveData<Resource<List<ProductCategory>>> live) {
        if (!r.isSuccess()) {
            live.setValue(Resource.error(r.message, r.code));
            return;
        }
        HomeResponses.CategoryPage page = r.data == null ? null : r.data.data;
        if (page != null && page.rows != null) {
            for (ProductCategory k : page.rows) {
                if (k != null) {
                    all.add(k);
                }
            }
        }
        String next = page == null || page.links == null ? null : page.links.next;
        if (next == null || next.trim().isEmpty() || page.rows == null || page.rows.isEmpty()) {
            live.setValue(Resource.success(all));
            return;
        }
        enqueue(api.getProductCategoriesPage(next), body -> body, n -> categoryPage(n, all, live));
    }

    /**
     * Every product of a category: the pages of {@code GET buyer/products?product_category_id=}, followed to the
     * last. Their {@code lowest_selling_price} goes into the price cache, so the tiles need no price request.
     */
    public void getProductInThisCategory(String productCategoryId, ResultCallback<List<HomeProduct>> callback) {
        enqueue(productApi.buyerProductsInCategory(ALL_LIMIT, productCategoryId), ProductRepository::page,
                r -> categoryProducts(r, new ArrayList<>(), callback));
    }

    private void categoryProducts(Resource<Paged<BuyerProduct>> r, List<HomeProduct> all,
                                  ResultCallback<List<HomeProduct>> callback) {
        if (!r.isSuccess() || r.data == null) {
            callback.onResult(r.isSuccess() ? Resource.success(all) : Resource.error(r.message, r.code));
            return;
        }
        for (BuyerProduct p : r.data.items) {
            LowestPrice price = p.tilePrice();
            priceCache.put(p.id, price == null ? NO_PRICE : price);
            all.add(p.toHomeProduct());
        }
        if (r.data.next == null || r.data.items.isEmpty()) {
            callback.onResult(Resource.success(all));
            return;
        }
        enqueue(productApi.buyerProductsPage(r.data.next), ProductRepository::page,
                n -> categoryProducts(n, all, callback));
    }

    /**
     * Lowest unit price of a product for its tile ({@code lowest_selling_price} of {@code GET buyer/products/:id}).
     * The result is null when the product has no price. Answers from a memory cache when possible; tiles from
     * {@code GET buyer/products} are cached already.
     */
    public void getLowestPrice(String productId, ResultCallback<LowestPrice> callback) {
        LowestPrice cached = priceCache.get(productId);
        if (cached != null) {
            callback.onResult(Resource.success(cached == NO_PRICE ? null : cached));
            return;
        }
        enqueue(productApi.buyerProduct(productId == null ? "" : productId), body -> {
            LowestPrice price = body == null || body.data == null ? null : body.data.tilePrice();
            priceCache.put(productId, price == null ? NO_PRICE : price);
            return price;
        }, callback);
    }

    /** Forget cached prices (pull-to-refresh). */
    public void clearPriceCache() {
        priceCache.clear();
    }

    private static <T> List<T> nonNull(@Nullable List<T> list) {
        return list == null ? new ArrayList<T>() : list;
    }
}
