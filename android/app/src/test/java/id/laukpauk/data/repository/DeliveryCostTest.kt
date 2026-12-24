package id.laukpauk.data.repository

import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.model.setting.SettingResponses
import id.laukpauk.data.remote.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** Delivery cost = `distance_km` of the delivery address × `delivery_cost_per_km` of buyer/setting. */
class DeliveryCostTest {

    @Test
    fun cost_isDistanceTimesCostPerKm() {
        assertEquals(15000, CheckoutRepository.deliveryCost(3, 5000))
        assertEquals(0, CheckoutRepository.deliveryCost(0, 5000))
        assertEquals(0, CheckoutRepository.deliveryCost(-1, 5000))
    }

    @Test
    fun setting_readsDeliveryCostPerKm() {
        val json = """{"status_code":200,"data":{"vacation_mode":false,"delivery_origin_longitude":"98.66",
        "delivery_origin_latitude":"3.58","delivery_cost_per_km":5000,
        "delivery_max_distance_km":20,"payment_terms":"1h0m0s"}}"""
        val body = parseJson<SettingResponses.Buyer>(json)
        assertEquals(5000, body.data!!.deliveryCostPerKm)
        assertEquals(20, body.data!!.deliveryMaxDistanceKm)
    }

    @Test
    fun address_isFoundByItsPoint() {
        val home = address("3.5952", "98.6722", 3)
        val office = address("3.6", "98.7", 7)
        val all = listOf(home, office)
        assertSame(office, AddressRepository.at(all, "3.60", "98.70"))
        assertSame(home, AddressRepository.at(all, " 3.5952", "98.6722 "))
        assertNull(AddressRepository.at(all, "3.5953", "98.6722"))
        assertNull(AddressRepository.at(all, null, "98.6722"))
        assertNull(AddressRepository.at(null, "3.6", "98.7"))
    }

    private fun address(lat: String, lng: String, km: Long): BuyerAddress {
        val a = BuyerAddress()
        a.id = lat
        a.destinationLatitude = lat
        a.destinationLongitude = lng
        a.distanceKm = km
        return a
    }
}
