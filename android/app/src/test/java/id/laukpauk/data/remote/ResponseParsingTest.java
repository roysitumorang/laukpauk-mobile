package id.laukpauk.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.squareup.moshi.Moshi;

import org.junit.Test;

import id.laukpauk.data.model.cart.BuyerCart;
import id.laukpauk.data.model.cart.BuyerCartItem;
import id.laukpauk.data.model.cart.CartResponses;
import id.laukpauk.data.model.home.HomeResponses;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.model.orders.BuyerTransactionResponses;
import id.laukpauk.data.model.product.BuyerProduct;
import id.laukpauk.data.model.product.ProductResponses;
import id.laukpauk.data.model.voucher.Voucher;
import id.laukpauk.data.model.voucher.VoucherResponses;

/**
 * What the main responses become when the backend leaves a value out or sends null, "" or false for it. These record
 * how the DTOs behave today, so a rewrite of them can't change it unnoticed.
 */
public class ResponseParsingTest {

    /** The ways the backend says "nothing". */
    private static final String[] NOTHING = {"null", "\"\"", "false"};

    private final Moshi moshi = ApiClient.createMoshi();

    private <T> T parse(Class<T> type, String json) throws Exception {
        return moshi.adapter(type).fromJson(json);
    }

    /** {@code {"a":<value>,"b":<value>}}. */
    private static String all(String value, String... keys) {
        StringBuilder json = new StringBuilder("{");
        for (String key : keys) {
            json.append(json.length() > 1 ? "," : "").append('"').append(key).append("\":").append(value);
        }
        return json.append('}').toString();
    }

    @Test
    public void envelopesWithoutDataHaveNull() throws Exception {
        for (String json : new String[] {"{}", "{\"data\":null}", "{\"data\":\"\"}", "{\"data\":false}"}) {
            assertNull(json, parse(CartResponses.BuyerCartEnvelope.class, json).data);
            assertNull(json, parse(ProductResponses.BuyerProducts.class, json).data);
            assertNull(json, parse(ProductResponses.BuyerProductDetail.class, json).data);
            assertNull(json, parse(BuyerTransactionResponses.One.class, json).data);
            assertNull(json, parse(BuyerTransactionResponses.Page.class, json).data);
            assertNull(json, parse(VoucherResponses.BuyerVouchers.class, json).data);
            assertNull(json, parse(HomeResponses.Banners.class, json).data);
            assertNull(json, parse(HomeResponses.ContentList.class, json).data);
        }
    }

    @Test
    public void nullTextStaysNull() throws Exception {
        assertNull(parse(BuyerCartItem.class, "{\"note\":null}").note);
        assertNull(parse(BuyerProduct.class, "{\"name\":null}").name);
        assertNull(parse(BuyerTransaction.class, "{\"payment_code\":null}").paymentCode);
        assertNull(parse(Voucher.class, "{\"photo_url\":null}").photo);
        assertEquals("", parse(BuyerCartItem.class, "{\"note\":\"\"}").note);
    }

    @Test
    public void cart() throws Exception {
        for (String nothing : NOTHING) {
            BuyerCart cart = parse(BuyerCart.class,
                    all(nothing, "quantity", "items", "gift", "skipped_product_variant_ids"));
            assertEquals(nothing, 0, cart.quantity);
            assertNull(nothing, cart.items);
            assertNull(nothing, cart.gift);
            assertNull(nothing, cart.skippedProductVariantIds);
            assertEquals(nothing, 0, cart.total());

            BuyerCartItem item = parse(BuyerCartItem.class,
                    all(nothing, "quantity", "selling_price", "sale_price", "discount_type", "product_ready_stock"));
            assertEquals(nothing, 0, item.quantity);
            assertEquals(nothing, 0, item.sellingPrice);
            assertEquals(nothing, 0, item.salePrice);
            assertEquals(nothing, 0, item.discountType);
            assertFalse(nothing, item.productReadyStock);
        }
        // in stock unless the backend says otherwise
        assertTrue(parse(BuyerCartItem.class, "{}").productReadyStock);
        // a null row is kept, and total() skips it
        BuyerCart cart = parse(BuyerCart.class,
                "{\"quantity\":\"2\",\"items\":[null,{\"quantity\":\"2\",\"selling_price\":\"1500\"}]}");
        assertEquals(2, cart.quantity);
        assertEquals(2, cart.items.size());
        assertEquals(3000, cart.total());
    }

    @Test
    public void product() throws Exception {
        for (String nothing : NOTHING) {
            BuyerProduct product = parse(BuyerProduct.class, all(nothing, "ready_stock", "product_type",
                    "lowest_selling_price", "variants", "other_products", "bought_together"));
            assertFalse(nothing, product.readyStock);
            assertFalse(nothing, product.isPack());
            assertNull(nothing, product.tilePrice());
            assertNull(nothing, product.variants);
            assertNull(nothing, product.otherProducts);
            assertNull(nothing, product.boughtTogether);
        }
        BuyerProduct product = parse(BuyerProduct.class, "{\"id\":15,\"ready_stock\":\"1\",\"product_type\":\"1\","
                + "\"variants\":[{\"selling_price\":\"1500\",\"sale_price\":null}]}");
        assertEquals("15", product.id);
        assertTrue(product.readyStock);
        assertTrue(product.isPack());
        assertEquals(1500, product.variants.get(0).price());
    }

    @Test
    public void transaction() throws Exception {
        for (String nothing : NOTHING) {
            BuyerTransaction t = parse(BuyerTransaction.class, all(nothing, "status", "sub_status", "payment_amount",
                    "payment_instructions", "items"));
            assertEquals(nothing, BuyerTransaction.STATUS_PENDING, t.displayStatus());
            assertEquals(nothing, 0, t.paymentAmount);
            assertNull(nothing, t.paymentInstructions);
            assertNull(nothing, t.items);
        }
        // these numbers tell "none" (null) from 0, which has a meaning of its own
        String[] nullable = {"voucher_type", "payment_type", "payment_gateway", "payment_status"};
        for (String json : new String[] {"{}", all("null", nullable), all("\"\"", nullable)}) {
            BuyerTransaction t = parse(BuyerTransaction.class, json);
            assertNull(json, t.voucherType);
            assertFalse(json, t.isDeliveryVoucher());
            assertNull(json, t.paymentType);
            assertNull(json, t.paymentGateway);
            assertNull(json, t.paymentStatus);
        }
        BuyerTransaction zero = parse(BuyerTransaction.class, all("0", nullable));
        assertEquals(Integer.valueOf(BuyerTransaction.PAYMENT_TYPE_CODE), zero.paymentType);
        assertTrue(zero.isDeliveryVoucher());

        BuyerTransaction t = parse(BuyerTransaction.class,
                "{\"payment_instructions\":{\"title\":null,\"steps\":[\"Buka aplikasi\"]}}");
        assertNotNull(t.paymentInstructions);
        assertNull(t.paymentInstructions.title);
        assertEquals("Buka aplikasi", t.paymentInstructions.steps.get(0));
    }

    @Test
    public void voucher() throws Exception {
        for (String nothing : NOTHING) {
            Voucher v = parse(Voucher.class, all(nothing, "minimum_purchase", "discount", "voucher_type",
                    "excluded_product_ids", "excluded_products"));
            assertEquals(nothing, 0, v.minimumShopping);
            assertEquals(nothing, 0, v.value);
            assertTrue(nothing, v.isDeliveryCost());
            assertNull(nothing, v.excludedProductIds);
            assertNull(nothing, v.excludedProducts);
            assertFalse(nothing, v.excludes("p1"));
        }
    }

    @Test
    public void homeSections() throws Exception {
        for (String nothing : NOTHING) {
            HomeResponses.ContentData section = parse(HomeResponses.ContentData.class,
                    all(nothing, "content_type", "items"));
            assertEquals(nothing, HomeResponses.ContentData.TYPE_PRODUCTS, section.contentType);
            assertNull(nothing, section.items);
            assertTrue(nothing, section.toContent().items.isEmpty());
        }
        // an item with neither a product nor a photo is left out
        HomeResponses.ContentData section = parse(HomeResponses.ContentData.class,
                "{\"items\":[{\"product\":false},{\"product\":{\"id\":\"p1\",\"ready_stock\":1}}]}");
        assertEquals(1, section.toContent().items.size());
        assertEquals("p1", section.toContent().items.get(0).id);
        assertTrue(section.toContent().items.get(0).stockAvailable);
    }
}
