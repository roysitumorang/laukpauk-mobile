package id.laukpauk.data.model.setting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import id.laukpauk.data.remote.ApiClient;

/** {@code GET buyer/setting} → the values the app reads. */
public class BuyerSettingTest {

    @Test
    public void readsStoreReferralAndBankValues() throws Exception {
        BuyerSetting s = ApiClient.createMoshi().adapter(SettingResponses.Buyer.class).fromJson(
                "{\"status_code\":200,\"data\":{\"voucher_enabled\":true,\"referral_points_enabled\":true,"
                        + "\"referral_points_minimum_shopping_cost\":60000,\"referrer_points_amount\":25000,"
                        + "\"referrer_points_slots\":[10000,15000],\"referee_points\":7500,"
                        + "\"delivery_cost_per_km\":3000,\"whatsapp_phone_number\":\"+628116099887\","
                        + "\"bank_account_number\":\"1234567890\",\"bank_account_holder\":\"PT Laukpauk\","
                        + "\"privacy_policy_url\":\"https://laukpauk.id/kebijakan-privasi\"}}").data;
        assertTrue(s.referralPointsEnabled);
        assertEquals(25000, s.referrerPointsAmount);
        assertEquals(7500, s.refereePoints);
        assertEquals("628116099887", s.whatsappDigits());
        assertEquals("1234567890", s.bankAccountNumber);
        assertEquals("PT Laukpauk", s.bankAccountHolder);
        assertEquals("https://laukpauk.id/kebijakan-privasi", s.privacyPolicyUrl);
        assertEquals(3000, s.deliveryCostPerKm);
    }

    @Test
    public void contactUsFollowsTheMessagingChannel() throws Exception {
        String json = "{\"status_code\":200,\"data\":{\"whatsapp_phone_number\":\"+628116099887\","
                + "\"telegram_phone_number\":\"+6281234567890\",\"messaging_channel\":\"%s\"}}";
        BuyerSetting telegram = ApiClient.createMoshi().adapter(SettingResponses.Buyer.class)
                .fromJson(String.format(json, "telegram")).data;
        assertTrue(telegram.contact().telegram);
        assertEquals("https://t.me/+6281234567890", telegram.contact().url);
        BuyerSetting whatsapp = ApiClient.createMoshi().adapter(SettingResponses.Buyer.class)
                .fromJson(String.format(json, "whatsapp")).data;
        assertFalse(whatsapp.contact().telegram);
        assertEquals("https://wa.me/628116099887", whatsapp.contact().url);
        // Telegram without a Telegram number, and an older backend: WhatsApp
        BuyerSetting noTelegramNumber = new BuyerSetting();
        noTelegramNumber.messagingChannel = "telegram";
        noTelegramNumber.whatsappPhoneNumber = "+628116099887";
        assertEquals("https://wa.me/628116099887", noTelegramNumber.contact().url);
        assertNull(new BuyerSetting().contact());
    }

    @Test
    public void noWhatsappNumberGivesNoDigits() {
        assertEquals("", new BuyerSetting().whatsappDigits());
    }
}
