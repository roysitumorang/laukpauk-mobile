package id.laukpauk.data.model.product;


/** Cheapest price of a product in the grid: {@code lowest_selling_price} of {@code GET buyer/products}. */
public class LowestPrice {
    /** Marker for "this product has no price list". */
    public static final LowestPrice NONE = new LowestPrice();

    public int price;
    public int discount;
    public int netPrice;

    /** Discount percentage of the gross price (0 when none). */
    public double discountPercentage() {
        return price == 0 ? 0 : (double) discount / price * 100;
    }
}
