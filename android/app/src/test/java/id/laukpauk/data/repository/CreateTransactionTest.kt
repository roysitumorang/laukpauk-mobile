package id.laukpauk.data.repository

import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.orders.BuyerTransactionResponses
import id.laukpauk.data.remote.ApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** `POST buyer/transactions`: the body the checkout sends and the transaction it gets back. */
class CreateTransactionTest {

    private fun item(id: String?, note: String? = null) = BuyerCartItem().also {
        it.id = id
        it.note = note
    }

    private fun order() = PaymentRepository.Order().apply {
        cartId = "cart-1"
        cartItems = listOf(item("item-1", " Potong kecil "), item("item-2"), item(null), null)
        recipientName = " Budi "
        recipientMobilePhone = "081234567890"
        buyerNote = "Titip satpam"
        deliveryAddressId = "address-1"
        deliveryDatetime = "2026-11-26T07:00:00+07:00"
        voucherId = "voucher-1"
        walletAmount = 10000
        paymentChannelId = "channel-1"
    }

    @Test
    fun bodyCarriesTheOrder() {
        assertEquals(
            mapOf(
                "cart_id" to "cart-1",
                "items" to listOf(
                    mapOf("cart_item_id" to "item-1", "buyer_note" to "Potong kecil"),
                    mapOf("cart_item_id" to "item-2", "buyer_note" to ""),
                ),
                "recipient_name" to "Budi",
                "recipient_mobile_phone" to "081234567890",
                "buyer_note" to "Titip satpam",
                "delivery_address_id" to "address-1",
                "delivery_datetime" to "2026-11-26T07:00:00+07:00",
                "points_discounted" to false,
                "voucher_id" to "voucher-1",
                "wallet_discounted" to true,
                "wallet_amount" to 10000L,
                "payment_channel_id" to "channel-1",
            ),
            PaymentRepository.transactionBody(order()),
        )
    }

    @Test
    fun pointsLeaveTheVoucherOutAndNoWalletIsNotDiscounted() {
        val body = PaymentRepository.transactionBody(order().apply {
            pointsDiscounted = true
            walletAmount = 0
            paymentChannelId = null
        })
        assertEquals(true, body["points_discounted"])
        assertFalse("voucher_id" in body)
        assertEquals(false, body["wallet_discounted"])
        assertEquals(0L, body["wallet_amount"])
        assertFalse("payment_channel_id" in body)
    }

    @Test
    fun readsTheCreatedTransaction() {
        val t = ApiClient.createMoshi().adapter(BuyerTransactionResponses.One::class.java).fromJson(
            """{"status_code":201,"status":"Created","message":"transaction created successfully","data":{"id":"t1",
                "reference_number":"26330-1-ABCD","status":0,"payment_amount":54321,
                "payment_due_date":"2026-11-26T00:34:00+07:00","payment_channel_id":"channel-1",
                "payment_channel_name":"BCA Virtual Account","payment_gateway":1,"payment_type":0,
                "payment_code":"1234567890","payment_url":null,"payment_status":0,
                "payment_instructions":{"title":"Cara bayar","steps":["Buka m-banking","Transfer"]},"items":[]}}"""
        )!!.data!!
        assertEquals("t1", t.id)
        assertEquals("26330-1-ABCD", t.referenceNumber)
        assertEquals(54321, t.paymentAmount)
        assertEquals("BCA Virtual Account", t.paymentChannelName)
        assertEquals(BuyerTransaction.PAYMENT_TYPE_CODE, t.paymentType)
        assertEquals("1234567890", t.paymentCode)
        assertNull(t.paymentUrl)
        assertEquals(0, t.paymentStatus)
        assertEquals(2, t.paymentInstructions!!.steps!!.size)
    }

    @Test
    fun validPromoCodeSendsItsPromotionId() {
        val body = PaymentRepository.transactionBody(order().apply { promotionId = "promotion-1" })
        assertEquals("promotion-1", body["promotion_id"])
        assertFalse("promotion_id" in PaymentRepository.transactionBody(order()))
    }
}
