package id.laukpauk.data.model.product;


import androidx.annotation.Nullable;


import java.util.List;

/** A unit product as listed in the product list / the detail screen (fields vary per endpoint). */
public class Product {
    public String id;
    public String name;
    public String photo;
    public String productCategoryName;
    public String remarks;
    public String shortDescription;
    /** null when the endpoint doesn't send it (= available). */
    @Nullable public Boolean stockAvailable;
    /** The completed orders of the last 30 days holding the product ("N pesanan dalam 30 hari"). */
    public long orders30Days;
    /** Active promos; only the size matters (dynamic payload). */
    @Nullable public List<Object> promo;

    public boolean isStockAvailable() {
        return stockAvailable == null || stockAvailable;
    }

    public boolean isInActivePromo() {
        return promo != null && !promo.isEmpty();
    }
}
