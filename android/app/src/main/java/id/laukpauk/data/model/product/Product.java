package id.laukpauk.data.model.product;

import com.squareup.moshi.Json;

import androidx.annotation.Nullable;


import java.util.List;

/** A unit product as listed in the product list / the detail screen (fields vary per endpoint). */
public class Product {
    public String id;
    @Json(name = "nama")
    public String name;
    @Json(name = "foto")
    public String photo;
    @Json(name = "namaKategoriProduk")
    public String productCategoryName;
    @Json(name = "keterangan")
    public String remarks;
    @Json(name = "keteranganSingkat")
    public String shortDescription;
    /** null when the endpoint doesn't send it (= available). */
    @Json(name = "stokAvailable")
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
