package id.laukpauk.data.model.gift;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import id.laukpauk.data.model.cart.CartResponses;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.remote.ApiClient;

/** The gift of {@code GET buyer/gifts}, of the cart, and the copy an order keeps. */
public class GiftJsonTest {

    @Test
    public void readsTheGifts() throws Exception {
        GiftResponses.Gifts body = ApiClient.createMoshi().adapter(GiftResponses.Gifts.class).fromJson(
                "{\"data\":[{\"id\":\"g1\",\"record_status\":0,\"name\":\"Payung Lipat\",\"photo\":\"p.webp\","
                        + "\"photo_url\":\"https://sadia.id/images/p.webp\",\"description\":\"Untuk musim hujan\","
                        + "\"minimum_purchase\":150000,\"valid_from\":\"2026-12-01T00:00:00+07:00\","
                        + "\"valid_until\":\"2026-12-31T23:59:59+07:00\",\"quota\":25},"
                        + "{\"id\":\"g2\",\"name\":\"Tas\",\"photo\":null,\"photo_url\":null,\"minimum_purchase\":50000}]}");
        assertEquals(2, body.data.size());
        Gift g = body.data.get(0);
        assertEquals("Payung Lipat", g.name);
        assertEquals("https://sadia.id/images/p.webp", g.photo);
        assertEquals(150000, g.minimumPurchase);
        assertNull(body.data.get(1).photo);
    }

    @Test
    public void readsTheCartGift() throws Exception {
        CartResponses.BuyerCartEnvelope body = ApiClient.createMoshi().adapter(CartResponses.BuyerCartEnvelope.class)
                .fromJson("{\"data\":{\"id\":\"c1\",\"quantity\":1,\"items\":[],\"gift_id\":\"g1\","
                        + "\"gift\":{\"id\":\"g1\",\"name\":\"Payung Lipat\",\"minimum_purchase\":150000}}}");
        assertEquals("Payung Lipat", body.data.gift.name);
        CartResponses.BuyerCartEnvelope none = ApiClient.createMoshi().adapter(CartResponses.BuyerCartEnvelope.class)
                .fromJson("{\"data\":{\"id\":\"c1\",\"quantity\":0,\"items\":[],\"gift_id\":null,\"gift\":null}}");
        assertNull(none.data.gift);
    }

    @Test
    public void readsTheOrderGift() throws Exception {
        BuyerTransaction t = ApiClient.createMoshi().adapter(BuyerTransaction.class).fromJson(
                "{\"id\":\"t1\",\"gift_id\":\"g1\",\"gift_name\":\"Payung Lipat\",\"gift_description\":\"Untuk musim hujan\","
                        + "\"gift_photo\":\"p.webp\",\"gift_photo_url\":\"https://sadia.id/images/p.webp\"}");
        assertEquals("Payung Lipat", t.giftName);
        assertEquals("Untuk musim hujan", t.giftDescription);
        assertEquals("https://sadia.id/images/p.webp", t.giftPhoto);
    }
}
