package id.laukpauk.data.model.setting

import id.laukpauk.data.remote.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `GET buyer/setting` → the values the app reads. */
class BuyerSettingTest {

    @Test
    fun readsStoreReferralAndBankValues() {
        val s = parseJson<SettingResponses.Buyer>(
            """{"status_code":200,"data":{"voucher_enabled":true,"referral_points_enabled":true,
                "referral_points_minimum_shopping_cost":60000,"referrer_points_amount":25000,
                "referrer_points_slots":[10000,15000],"referee_points":7500,
                "delivery_cost_per_km":3000,"whatsapp_phone_number":"+628116099887",
                "bank_account_number":"1234567890","bank_account_holder":"PT Laukpauk",
                "privacy_policy_url":"https://laukpauk.id/kebijakan-privasi"}}""",
        ).data!!
        assertTrue(s.referralPointsEnabled)
        assertEquals(25000, s.referrerPointsAmount)
        assertEquals(7500, s.refereePoints)
        assertEquals("628116099887", s.whatsappDigits())
        assertEquals("1234567890", s.bankAccountNumber)
        assertEquals("PT Laukpauk", s.bankAccountHolder)
        assertEquals("https://laukpauk.id/kebijakan-privasi", s.privacyPolicyUrl)
        assertEquals(3000, s.deliveryCostPerKm)
    }

    @Test
    fun contactUsFollowsTheMessagingChannel() {
        val json = """{"status_code":200,"data":{"whatsapp_phone_number":"+628116099887",
        "telegram_phone_number":"+6281234567890","messaging_channel":"%s"}}"""
        val telegram = parseJson<SettingResponses.Buyer>(json.format("telegram")).data!!
        assertTrue(telegram.contact()!!.telegram)
        assertEquals("https://t.me/+6281234567890", telegram.contact()!!.url)
        val whatsapp = parseJson<SettingResponses.Buyer>(json.format("whatsapp")).data!!
        assertFalse(whatsapp.contact()!!.telegram)
        assertEquals("https://wa.me/628116099887", whatsapp.contact()!!.url)
        // Telegram without a Telegram number, and an older backend: WhatsApp
        val noTelegramNumber = BuyerSetting()
        noTelegramNumber.messagingChannel = "telegram"
        noTelegramNumber.whatsappPhoneNumber = "+628116099887"
        assertEquals("https://wa.me/628116099887", noTelegramNumber.contact()!!.url)
        assertNull(BuyerSetting().contact())
    }

    @Test
    fun noWhatsappNumberGivesNoDigits() {
        assertEquals("", BuyerSetting().whatsappDigits())
    }
}
