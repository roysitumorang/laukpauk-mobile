package id.laukpauk.data.model.voucher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import id.laukpauk.data.model.cart.BuyerCartItem;
import id.laukpauk.data.remote.ApiClient;

/** A voucher's excluded products count toward neither its minimum purchase nor its discount. */
public class VoucherExcludedProductsTest {

    private static final String LIST = "{\"data\":[{\"id\":\"v1\",\"voucher_type\":1,\"discount\":20000,"
            + "\"minimum_purchase\":10000,\"excluded_products_count\":1,\"excluded_product_ids\":[\"beras\"]}]}";

    private static final String DETAIL = "{\"data\":{\"id\":\"v1\",\"voucher_type\":1,\"excluded_products_count\":2,"
            + "\"excluded_product_ids\":[\"beras\",\"minyak\"],\"excluded_products\":["
            + "{\"product_id\":\"beras\",\"product_name\":\"Beras 5 kg\",\"product_photo\":\"b.webp\","
            + "\"product_photo_url\":\"https://sadia.id/images/b.webp\",\"product_record_status\":0},"
            + "{\"product_id\":\"minyak\",\"product_name\":\"Minyak Goreng\",\"product_photo\":\"m.webp\","
            + "\"product_photo_url\":\"https://sadia.id/images/m.webp\",\"product_record_status\":0}]}}";

    private static BuyerCartItem item(String productId, long price, long quantity) {
        BuyerCartItem item = new BuyerCartItem();
        item.productId = productId;
        item.sellingPrice = price;
        item.quantity = quantity;
        return item;
    }

    private static Voucher listed() throws Exception {
        return ApiClient.createMoshi().adapter(VoucherResponses.BuyerVouchers.class).fromJson(LIST).data.get(0);
    }

    @Test
    public void readsTheExcludedProducts() throws Exception {
        Voucher v = listed();
        assertEquals(1, v.excludedProductsCount);
        assertEquals(Arrays.asList("beras"), v.excludedProductIds);
        Voucher detail = ApiClient.createMoshi().adapter(VoucherResponses.BuyerVoucher.class).fromJson(DETAIL).data;
        assertEquals(2, detail.excludedProducts.size());
        assertEquals("Minyak Goreng", detail.excludedProducts.get(1).productName);
        assertEquals("https://sadia.id/images/b.webp", detail.excludedProducts.get(0).productPhoto);
    }

    @Test
    public void onlyTheItemsItAppliesToCount() throws Exception {
        Voucher v = listed();
        List<BuyerCartItem> cart = Arrays.asList(item("bayam", 3000, 2), item("beras", 70000, 1));
        assertEquals(6000, v.eligibleShoppingCost(cart, 76000));
        assertFalse(v.canUse(v.eligibleShoppingCost(cart, 76000)));
        assertEquals(1, v.excludedItemCount(cart));
        // a shopping voucher takes at most the eligible items' cost
        assertEquals(6000, v.deduction(v.eligibleShoppingCost(cart, 76000), 8000));
        List<BuyerCartItem> more = Arrays.asList(item("bayam", 3000, 4), item("beras", 70000, 1));
        assertTrue(v.canUse(v.eligibleShoppingCost(more, 82000)));
    }

    @Test
    public void withoutExclusionsOrItemsTheWholeCartCounts() throws Exception {
        Voucher v = listed();
        v.excludedProductIds = null;
        List<BuyerCartItem> cart = Arrays.asList(item("bayam", 3000, 2), item("beras", 70000, 1));
        assertEquals(76000, v.eligibleShoppingCost(cart, 76000));
        assertEquals(0, v.excludedItemCount(cart));
        assertEquals(76000, listed().eligibleShoppingCost(null, 76000));
    }
}
