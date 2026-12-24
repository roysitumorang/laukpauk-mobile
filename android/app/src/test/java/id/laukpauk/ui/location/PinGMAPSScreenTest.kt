package id.laukpauk.ui.location

import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The address picker around the map; the map itself needs Google Play services. */
class PinGMAPSScreenTest : ScreenTest() {

    private fun result(): String? =
        activity.navController.currentBackStackEntry!!.savedStateHandle.get<String>(PinGMAPSFragment.RESULT_KEY)

    @Test
    fun `a searched place is answered to the screen before`() {
        backend.answer("GET buyer/geocode?latitude=1.5&longitude=2.5", """{"data":{"address":"Jl. Awal"}}""")
        backend.answer(
            "GET buyer/places?q=monas",
            """{"data":[{"name":"Monas","address":"Jl. Medan Merdeka","latitude":"-6.1","longitude":"106.8"}]}""",
        )
        backend.answer("GET buyer/places?q=zzz", """{"data":[]}""")
        open(R.id.pinGMAPSFragment, "currentLatitude" to "1.5", "currentLongitude" to "2.5", "appBarText" to "Pilih")
        assertTrue(texts().toString(), texts().containsAll(listOf("Pilih", "Tetapkan Lokasi")))
        type("zzz")
        assertTrue(texts().toString(), "Lokasi yang kamu cari tidak ada" in texts())
        type("monas")
        assertTrue(texts().toString(), "Jl. Medan Merdeka" in texts())
        tap("Monas")
        assertFalse("Jl. Medan Merdeka" in texts())
        tap("Tetapkan Lokasi")
        assertEquals("homePageFragment", screen)
        assertEquals("""{"formattedAddress":"Jl. Medan Merdeka","lat":"-6.1","lng":"106.8"}""", result())
    }

    @Test
    fun `the start position is answered when nothing else is picked`() {
        open(R.id.pinGMAPSFragment, "currentLatitude" to "1.5", "currentLongitude" to "2.5")
        assertTrue("Pilih Alamat Pengantaran" in texts())
        rotate()
        tap("Tetapkan Lokasi")
        assertEquals("""{"formattedAddress":"Alamat Tidak Diketahui","lat":"1.5","lng":"2.5"}""", result())
    }

    @Test
    fun `going back answers nothing`() {
        open(R.id.pinGMAPSFragment)
        back()
        assertEquals("homePageFragment", screen)
        assertNull(result())
    }
}
