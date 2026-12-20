package id.laukpauk.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.product.ProductResponses;
import id.laukpauk.data.Paged;
import id.laukpauk.data.model.product.BuyerProduct;
import id.laukpauk.data.model.product.LowestPrice;
import id.laukpauk.data.model.product.UnitSheetData;
import id.laukpauk.data.remote.ProductApi;

/** Unit products: the list, detail, prices, "other products" and the data of the unit picker sheet. */
public class ProductRepository extends BaseRepository {

    private final ProductApi api;

    public ProductRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(ProductApi.class);
    }

    /**
     * Counts a view of the product's detail for "Terakhir dilihat"; only when signed in, and a failure is ignored
     * (the detail doesn't depend on it).
     */
    public void recordView(String productId) {
        if (authToken().isEmpty()) {
            return;
        }
        enqueue(api.view(productId), body -> null, result -> { });
    }

    /** "Sering dibeli bersamaan" of a cart: the products often bought with {@code productIds}, best first. */
    public void getBoughtTogether(List<String> productIds, ResultCallback<List<BuyerProduct>> callback) {
        enqueue(api.boughtTogether(android.text.TextUtils.join(",", productIds)), body -> page(body).items, callback);
    }

    /** Products per page of {@code GET buyer/products} unless a screen asks for another count. */
    public static final int DEFAULT_LIMIT = 10;

    /** The first page of {@code GET buyer/products}; {@code q} (trimmed, null or blank = no filter) searches. */
    public void getBuyerProducts(@Nullable String q, int limit, ResultCallback<Paged<BuyerProduct>> callback) {
        getBuyerProducts(q, null, limit, callback);
    }

    /** As {@link #getBuyerProducts(String, int, ResultCallback)}, in the order {@code sortBy} (see ProductApi). */
    public void getBuyerProducts(@Nullable String q, @Nullable String sortBy, int limit,
                                 ResultCallback<Paged<BuyerProduct>> callback) {
        String query = q == null || q.trim().isEmpty() ? null : q.trim();
        enqueue(api.buyerProducts(limit, query, sortBy), ProductRepository::page, callback);
    }

    /** The page at {@code next} ({@code data.next} of the previous page). */
    public void getBuyerProductsPage(String next, ResultCallback<Paged<BuyerProduct>> callback) {
        enqueue(api.buyerProductsPage(next), ProductRepository::page, callback);
    }

    /** Rows and next-page URL of a {@code GET buyer/products} response (the payload is in {@code data}). */
    public static Paged<BuyerProduct> page(@Nullable ProductResponses.BuyerProducts body) {
        ProductResponses.Page data = body == null ? null : body.data;
        if (data == null) {
            return Paged.empty();
        }
        List<BuyerProduct> rows = new ArrayList<>();
        if (data.rows != null) {
            for (BuyerProduct p : data.rows) {
                if (p != null) {
                    rows.add(p);
                }
            }
        }
        return new Paged<>(rows, data.next);
    }

    /**
     * {@code GET buyer/products/:id}: the product with its variants. SUCCESS with null data = an empty answer;
     * a missing product answers 404, i.e. ERROR.
     */
    public LiveData<Resource<BuyerProduct>> getBuyerProduct(String productId) {
        return load(api.buyerProduct(productId == null ? "" : productId),
                (ProductResponses.BuyerProductDetail body) -> body == null ? null : body.data);
    }

    /**
     * The tile price of a product for the "Lihat semua" grid: {@code lowest_selling_price} of
     * {@code GET buyer/products/:id}; SUCCESS with {@link LowestPrice#NONE} when the product has no price.
     */
    public void getLowestPrice(String productId, ResultCallback<LowestPrice> callback) {
        enqueue(api.buyerProduct(productId == null ? "" : productId),
                body -> body == null || body.data == null ? LowestPrice.NONE : body.data.gridPrice(), callback);
    }

    /**
     * What the "Pilihan Satuan" sheet shows: the product with its variants ({@code GET buyer/products/:id}). A
     * failed request leaves the product null. Always SUCCESS.
     */
    public void loadUnitSheetData(String productId, ResultCallback<UnitSheetData> callback) {
        enqueue(api.buyerProduct(productId == null ? "" : productId), body -> body == null ? null : body.data, r -> {
            UnitSheetData data = new UnitSheetData();
            data.product = r.isSuccess() ? r.data : null;
            callback.onResult(Resource.success(data));
        });
    }
}
