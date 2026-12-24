package id.laukpauk.ui.location

import id.laukpauk.ScreenTest
import id.laukpauk.ui.delivery.DeliveryFlowViewModel
import id.laukpauk.ui.delivery.Place
import id.laukpauk.ui.nav.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The address picker around the map; the map itself needs Google Play services. */
class PinGMAPSScreenTest : ScreenTest() {

    private fun result(): Place? = DeliveryFlowViewModel.of(activity).state.value.place

    @Test
    fun `a searched place is the delivery address`() {
        backend.answer("GET buyer/geocode?latitude=1.5&longitude=2.5", """{"data":{"address":"Jl. Awal"}}""")
        backend.answer(
            "GET buyer/places?q=monas",
            """{"data":[{"name":"Monas","address":"Jl. Medan Merdeka","latitude":"-6.1","longitude":"106.8"}]}""",
        )
        backend.answer("GET buyer/places?q=zzz", """{"data":[]}""")
        open(Screen.PickOnMap("1.5", "2.5"))
        assertTrue(texts().toString(), texts().containsAll(listOf("Pilih Alamat Pengantaran", "Tetapkan Lokasi")))
        type("zzz")
        assertTrue(texts().toString(), "Lokasi yang kamu cari tidak ada" in texts())
        type("monas")
        assertTrue(texts().toString(), "Jl. Medan Merdeka" in texts())
        tap("Monas")
        assertFalse("Jl. Medan Merdeka" in texts())
        tap("Tetapkan Lokasi")
        assertEquals("Home", screen)
        assertEquals(Place("-6.1", "106.8", "Jl. Medan Merdeka"), result())
    }

    @Test
    fun `the start position is answered when nothing else is picked`() {
        open(Screen.PickOnMap("1.5", "2.5"))
        assertTrue("Pilih Alamat Pengantaran" in texts())
        rotate()
        tap("Tetapkan Lokasi")
        assertEquals(Place("1.5", "2.5", "Alamat Tidak Diketahui"), result())
    }

    @Test
    fun `going back answers nothing`() {
        open(Screen.PickOnMap())
        back()
        assertEquals("Home", screen)
        assertNull(result())
    }
}
