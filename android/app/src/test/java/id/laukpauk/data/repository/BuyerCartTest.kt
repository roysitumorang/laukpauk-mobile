package id.laukpauk.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;
import java.util.Map;

import id.laukpauk.data.model.cart.BuyerCart;
import id.laukpauk.data.model.cart.BuyerCartItem;
import id.laukpauk.data.model.cart.CartResponses;
import id.laukpauk.data.remote.ApiClient;

/** {@code POST buyer/cart} replaces the cart: the body keeps the current items and adds the chosen variant. */
public class BuyerCartTest {

    private static BuyerCart parse(String json) throws Exception {
        return ApiClient.createMoshi().adapter(CartResponses.BuyerCartEnvelope.class).fromJson(json).data;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> items(Map<String, Object> body) {
        return (List<Map<String, Object>>) body.get("items");
    }

    @Test
    public void addsToAnExistingVariant() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"user_id\":\"u1\",\"quantity\":3,\"items\":["
                + "{\"id\":\"i1\",\"product_variant_id\":\"v1\",\"quantity\":1},"
                + "{\"id\":\"i2\",\"product_variant_id\":\"v2\",\"quantity\":2}]}}");
        Map<String, Object> body = CartRepository.cartBody(cart, "v2", 1);
        assertEquals("c1", body.get("id"));
        List<Map<String, Object>> items = items(body);
        assertEquals(2, items.size());
        assertEquals("v1", items.get(0).get("product_variant_id"));
        assertEquals(1L, items.get(0).get("quantity"));
        assertEquals("v2", items.get(1).get("product_variant_id"));
        assertEquals(3L, items.get(1).get("quantity"));
    }

    @Test
    public void appendsANewVariant() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"quantity\":1,\"items\":["
                + "{\"product_variant_id\":\"v1\",\"quantity\":1}]}}");
        List<Map<String, Object>> items = items(CartRepository.cartBody(cart, "v9", 1));
        assertEquals(2, items.size());
        assertEquals("v9", items.get(1).get("product_variant_id"));
        assertEquals(1L, items.get(1).get("quantity"));
    }

    @Test
    public void emptyCartSendsNoId() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"00000000-0000-0000-0000-000000000000\","
                + "\"user_id\":\"u1\",\"quantity\":0,\"items\":null}}");
        Map<String, Object> body = CartRepository.cartBody(cart, "v1", 1);
        assertFalse(body.containsKey("id"));
        assertEquals(1, items(body).size());
        assertFalse(CartRepository.cartBody(null, "v1", 1).containsKey("id"));
    }

    @Test
    public void quantityBody_setsOrRemovesAVariant() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"items\":["
                + "{\"product_variant_id\":\"v1\",\"quantity\":1},"
                + "{\"product_variant_id\":\"v2\",\"quantity\":2}]}}");
        List<Map<String, Object>> set = items(CartRepository.quantityBody(cart, "v2", 5));
        assertEquals(2, set.size());
        assertEquals(5L, set.get(1).get("quantity"));
        List<Map<String, Object>> removed = items(CartRepository.quantityBody(cart, "v1", 0));
        assertEquals(1, removed.size());
        assertEquals("v2", removed.get(0).get("product_variant_id"));
    }

    @Test
    public void items_carryProductAndPrices() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"quantity\":4,\"items\":["
                + "{\"id\":\"i1\",\"product_variant_id\":\"v1\",\"product_id\":\"p1\","
                + "\"product_name\":\"Bayam\",\"product_photo\":\"bayam.webp\",\"product_photo_url\":\"https://sadia.id/images/bayam.webp\","
                + "\"product_ready_stock\":true,\"stock_unit\":\"ikat\",\"selling_price\":5000,"
                + "\"discount_type\":1,\"discount_rate\":10,\"discount_minimum_quantity\":3,"
                + "\"discount_amount\":500,\"sale_price\":4500,\"quantity\":3},"
                + "{\"id\":\"i2\",\"product_variant_id\":\"v2\",\"product_name\":\"Tahu\","
                + "\"stock_unit\":\"pcs\",\"selling_price\":2000,\"discount_minimum_quantity\":5,"
                + "\"discount_amount\":200,\"sale_price\":1800,\"quantity\":1}]}}");
        BuyerCartItem bayam = cart.items.get(0);
        assertEquals("Bayam", bayam.productName);
        assertEquals("ikat", bayam.stockUnit);
        assertTrue(bayam.discounted());       // 3 >= minimum 3
        assertEquals(4500, bayam.unitPrice());
        assertEquals(13500, bayam.lineTotal());
        BuyerCartItem tahu = cart.items.get(1);
        assertFalse(tahu.discounted());       // 1 < minimum 5
        assertEquals(2000, tahu.unitPrice());
        assertEquals(15500, cart.total());
    }

    @Test
    public void everyItemKeepsItsNote() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"items\":["
                + "{\"product_variant_id\":\"v1\",\"quantity\":1,\"note\":\"yang segar\"},"
                + "{\"product_variant_id\":\"v2\",\"quantity\":2,\"note\":\"\"}]}}");
        List<Map<String, Object>> added = items(CartRepository.cartBody(cart, "v2", 1));
        assertEquals("yang segar", added.get(0).get("note"));
        List<Map<String, Object>> quantity = items(CartRepository.quantityBody(cart, "v2", 4));
        assertEquals("yang segar", quantity.get(0).get("note"));
        List<Map<String, Object>> noted = items(CartRepository.noteBody(cart, "v2", "  potong kecil "));
        assertEquals("yang segar", noted.get(0).get("note"));
        assertEquals("potong kecil", noted.get(1).get("note"));
        assertEquals(2L, noted.get(1).get("quantity"));
        assertEquals("", items(CartRepository.noteBody(cart, "v1", "")).get(0).get("note"));
    }

    @Test
    public void checkoutNeedsATotalAboveZero() {
        assertFalse(CheckoutRepository.hasPositiveTotal(0));
        assertFalse(CheckoutRepository.hasPositiveTotal(-500));
        assertTrue(CheckoutRepository.hasPositiveTotal(1));
        assertEquals(0, new BuyerCart().total());
    }

    @Test
    public void addingSeveralVariantsAddsToExistingAndAppendsNew() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"quantity\":1,\"items\":["
                + "{\"product_variant_id\":\"v1\",\"quantity\":1,\"note\":\"n\"}]}}");
        java.util.Map<String, Long> q = new java.util.LinkedHashMap<>();
        q.put("v1", 2L);
        q.put("v2", 3L);
        List<Map<String, Object>> items = items(CartRepository.cartBody(cart, q, null));
        assertEquals(2, items.size());
        assertEquals("v1", items.get(0).get("product_variant_id"));
        assertEquals(3L, ((Number) items.get(0).get("quantity")).longValue());
        assertEquals("v2", items.get(1).get("product_variant_id"));
        assertEquals(3L, ((Number) items.get(1).get("quantity")).longValue());
    }

    @Test
    public void skippedVariantsAreRead() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"quantity\":1,\"items\":["
                + "{\"product_variant_id\":\"v1\",\"quantity\":1}],\"skipped_product_variant_ids\":[\"v2\",\"v3\"]}}");
        assertEquals(java.util.Arrays.asList("v2", "v3"), cart.skippedProductVariantIds);
        assertEquals(null, parse("{\"data\":{\"id\":\"c1\",\"quantity\":0,\"items\":[]}}").skippedProductVariantIds);
    }

    @Test
    public void addedVariantsTakeTheirNotesUnlessTheCartHasOne() throws Exception {
        BuyerCart cart = parse("{\"data\":{\"id\":\"c1\",\"quantity\":2,\"items\":["
                + "{\"product_variant_id\":\"v1\",\"quantity\":1,\"note\":\"mine\"},"
                + "{\"product_variant_id\":\"v2\",\"quantity\":1,\"note\":\"\"}]}}");
        java.util.Map<String, Long> q = new java.util.LinkedHashMap<>();
        q.put("v1", 1L);
        q.put("v2", 1L);
        q.put("v3", 2L);
        java.util.Map<String, String> notes = new java.util.HashMap<>();
        notes.put("v1", "old");
        notes.put("v2", "potong kecil");
        notes.put("v3", "yang segar");
        List<Map<String, Object>> items = items(CartRepository.cartBody(cart, q, notes));
        assertEquals(3, items.size());
        assertEquals("mine", items.get(0).get("note"));
        assertEquals("potong kecil", items.get(1).get("note"));
        assertEquals("v3", items.get(2).get("product_variant_id"));
        assertEquals("yang segar", items.get(2).get("note"));
    }
}
