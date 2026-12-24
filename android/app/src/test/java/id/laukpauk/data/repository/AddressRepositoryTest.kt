package id.laukpauk.data.repository

import id.laukpauk.data.model.address.AddressResponses
import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.remote.ApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** `GET buyer/delivery_addresses` payload and the create / update body. */
class AddressRepositoryTest {

    @Test
    fun list_readsRowsAndNext() {
        val body = ApiClient.createMoshi().adapter(AddressResponses.AddressList::class.java).fromJson(
            """{"status_code":200,"data":{"links":{"first":"x","previous":"","current":"x","next":"","last":"x"},
                "info":{"limit":100,"page":1,"pages":1,"total":1},"rows":[{"id":"a1","record_status":0,"user_id":"u1",
                "origin_longitude":"98.6","origin_latitude":"3.5","destination_longitude":98.67,
                "destination_latitude":"3.59","distance_km":4,"street_address":"Jl. Merdeka 1",
                "street_address_note":"Pagar hijau","label":"Rumah","main":true}]}}"""
        )!!
        val a = body.data!!.rows!![0]!!
        assertEquals("Rumah", a.label)
        assertEquals("Jl. Merdeka 1", a.streetAddress)
        assertTrue(a.main)
        assertTrue(a.hasLocation())
        assertEquals("98.67", a.destinationLongitude)
        assertEquals("3.59", a.destinationLatitude)
        assertEquals(4, a.distanceKm)
        assertEquals("Pagar hijau", a.streetAddressNote)
        assertEquals("", body.data!!.links!!.next)
    }

    @Test
    fun body_hasEveryFieldTrimmed() {
        val a = BuyerAddress().apply {
            destinationLatitude = " 3.59 "
            destinationLongitude = "98.67"
            streetAddress = "Jl. Merdeka 1 "
            label = "Kantor"
            main = true
        }
        assertEquals(
            mapOf(
                "destination_longitude" to "98.67", "destination_latitude" to "3.59",
                "street_address" to "Jl. Merdeka 1", "street_address_note" to "", "label" to "Kantor", "main" to true,
            ),
            AddressRepository.requestBody(a),
        )
    }
}
