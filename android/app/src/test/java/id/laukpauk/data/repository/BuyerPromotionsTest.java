package id.laukpauk.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

import id.laukpauk.data.model.promotion.BuyerPromotion;
import id.laukpauk.data.model.promotion.BuyerPromotionItem;
import id.laukpauk.data.model.promotion.BuyerPromotionResponses;
import id.laukpauk.data.remote.ApiClient;

/** GET buyer/promotions: product promotions with their items, flattened for the Promo grid. */
public class BuyerPromotionsTest {

    @Test
    public void flattensThePromotionsItems() throws Exception {
        BuyerPromotionResponses.Many many = ApiClient.createMoshi().adapter(BuyerPromotionResponses.Many.class).fromJson(
                "{\"data\":[{\"id\":\"p1\",\"promotion_type\":1,\"name\":\"Promo Gajian\",\"code\":null,\"items\":["
                        + "{\"id\":\"i1\",\"promotion_id\":\"p1\",\"product_id\":\"pr1\",\"product_name\":\"Ayam Potong\","
                        + "\"product_photo\":\"a.jpg\",\"product_photo_url\":\"https://api.laukpauk.id/photos/a.jpg\",\"stock_unit\":\"1 kg\","
                        + "\"selling_price\":42000,\"sale_price\":40000,\"promotion_discount\":5000,\"promo_price\":35000,"
                        + "\"max_quantity_per_buyer\":2,\"total_quantity\":10,\"sold_quantity\":3,\"bought\":false},"
                        + "{\"id\":\"i2\",\"promotion_id\":\"p1\",\"product_name\":\"Telur\",\"selling_price\":28000,"
                        + "\"sale_price\":28000,\"promo_price\":25000,\"max_quantity_per_buyer\":1,\"bought\":true}]}]}");
        assertEquals(BuyerPromotion.TYPE_PRODUCT, many.data.get(0).promotionType);
        List<BuyerPromotionItem> items = PromoRepository.items(many.data);
        assertEquals(2, items.size());
        BuyerPromotionItem first = items.get(0);
        assertEquals("Promo Gajian", first.promotionName);
        assertEquals(35000, first.promoPrice);
        assertEquals(2, first.maxQuantityPerBuyer);
        assertFalse(first.isBought());
        assertEquals(16.67, first.savingPercent(), 0.01);
        assertTrue(items.get(1).isBought());
    }
}
