package id.laukpauk.data.repository

import id.laukpauk.data.model.payment.PaymentChannelsResponse
import id.laukpauk.data.remote.ApiClient
import org.junit.Assert.assertEquals
import org.junit.Test

/** `GET buyer/payment_channels?amount=...`: the payment options at checkout. */
class BuyerPaymentChannelsTest {

    private fun parse(json: String) =
        ApiClient.createMoshi().adapter(PaymentChannelsResponse::class.java).fromJson(json)

    @Test
    fun readsTheChannels() {
        val channels = PaymentRepository.channels(parse(
            """{"status_code":200,"status":"OK","message":"","data":[
                {"id":"c1","name":"BCA Virtual Account","channel_code":"BCA_VIRTUAL_ACCOUNT"},
                {"id":"c2","name":"QRIS","channel_code":"QRIS"}]}"""
        ))
        assertEquals(2, channels.size)
        assertEquals("c1", channels[0].id)
        assertEquals("BCA Virtual Account", channels[0].name)
        assertEquals("BCA_VIRTUAL_ACCOUNT", channels[0].channelCode)
    }

    @Test
    fun noChannelsIsAnEmptyList() {
        assertEquals(0, PaymentRepository.channels(parse("""{"status_code":200,"data":null}""")).size)
        assertEquals(0, PaymentRepository.channels(null).size)
    }
}
