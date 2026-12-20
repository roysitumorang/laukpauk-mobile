package id.laukpauk.data.model.home;



/**
 * A product tile (the product list, konten items, category products, ListProduk). Only the keys the tiles use
 * are declared; the screens pass lists of these around as JSON text ({@code productListFragment.products}).
 */
public class HomeProduct {
    public String id;
    public String name;
    public String photo;
    public String productCategoryName;
    public String shortDescription;
    /** Missing = available. */
    public Boolean stockAvailable;
    /** Active promos; only "is there any" matters (dynamic: array, or false/"" when none). */
    public Object promo;

    public boolean isStockAvailable() {
        return stockAvailable == null || stockAvailable;
    }

    public boolean isInActivePromo() {
        return promo instanceof java.util.List && !((java.util.List<?>) promo).isEmpty();
    }
}
