package id.laukpauk.ui.delivery

import androidx.lifecycle.ViewModelProvider
import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.OffsetDateTime

/** Choosing the delivery address and schedule. */
class DeliveryFlowTest : ScreenTest() {

    private val told = mutableListOf<Boolean>()
    private val current get() = container.deliveryRepository.current()

    /** Where the flow runs. */
    private val flow
        get() = ViewModelProvider(activity.supportFragmentManager.findFragmentByTag("delivery_flow")!!)[DeliveryFlowViewModel::class.java]

    /** It isn't asked again after the activity was closed, because the old fragment is kept. */
    @Before
    fun forgetClosedActivity() = DeliveryFlowFragment::class.java.getDeclaredField("instance").run {
        isAccessible = true
        set(null, null)
    }

    private fun assertTexts(vararg expected: String) {
        val texts = texts()
        for (text in expected) assertTrue("$text in $texts", text in texts)
    }

    private fun assertNoTexts(vararg unexpected: String) {
        val texts = texts()
        for (text in unexpected) assertFalse("$text in $texts", text in texts)
    }

    private fun ask() {
        DeliveryFlow.ask(activity.currentFragment()!!) { told += it }
        idle()
    }

    private val home = """{"id":"a1","label":"Rumah","street_address":"Jl. Melati 1","street_address_note":"Pagar hijau",
        "main":true,"destination_latitude":"3.5","destination_longitude":"98.6"}"""

    private fun answerAddresses(vararg rows: String) =
        backend.answer("GET buyer/delivery_addresses?limit=100", """{"data":{"rows":[${rows.joinToString()}]}}""")

    private fun answerSchedules() {
        val now = OffsetDateTime.now().withNano(0)
        val times = listOf(now.minusHours(1), now.plusHours(20), now.plusHours(21)).joinToString { "\"$it\"" }
        backend.answer("GET buyer/delivery_plans/now", """{"data":{"id":"p1","delivery_times":[$times]}}""")
    }

    /** The location is found, as the permission and GPS would. */
    private fun located() {
        flow.onLocation("3.6", "98.7")
        idle()
    }

    @Test
    fun `an address of the list, then a schedule`() {
        signIn()
        answerAddresses(home, home.replace("a1", "a2").replace("Rumah", "Kantor").replace("Melati", "Mawar").replace("true", "false"))
        answerSchedules()
        ask()
        assertTexts("Alamat Pengantaran", "Rumah", "UTAMA", "Jl. Melati 1", "Pagar hijau", "Kantor", "Jl. Mawar 1", "Tambah Alamat Baru")
        assertEquals(1, texts().count { it == "UTAMA" })
        tap("Kantor")
        assertTexts("Jadwal Delivery", "Belanjaan anda akan diantar ke sekitar", "Jl. Mawar 1", "Buka", "Full")
        assertNoTexts("OK")
        tap("Full") // closed
        assertNoTexts("OK")
        rotate()
        tap("Buka")
        rotate()
        tap("OK")
        assertTrue(current.isSet)
        assertEquals("Jl. Mawar 1", current.address)
        assertEquals("3.5", current.latitude)
    }

    @Test
    fun `the caller is told whether a selection was saved`() {
        signIn()
        answerAddresses(home)
        answerSchedules()
        ask()
        tap("Tutup")
        assertEquals(listOf(false), told)
        ask()
        tap("Rumah")
        tap("Nanti Saja")
        assertEquals(listOf(false, false), told)
        assertFalse(current.isSet)
        ask()
        tap("Rumah")
        tap("Buka")
        tap("OK")
        assertEquals(listOf(false, false, true), told)
    }

    @Test
    fun `no schedules, and no addresses without a connection`() {
        signIn()
        ask()
        assertTrue(texts().any { it.startsWith("Gagal memuat daftar alamat.") })
        tap("OK")
        assertEquals(listOf(false), told)
        answerAddresses(home)
        ask()
        tap("Rumah")
        assertTexts("Tidak ada jadwal pengantaran")
        assertNoTexts("OK")
    }

    @Test
    fun `without a location`() {
        signIn()
        answerAddresses()
        ask()
        assertTexts("Aktifkan Lokasi")
        tap("Nanti")
        assertTexts("Supaya mamak bisa belanja, aktifkan GPSnya dulu ya mak :)")
        tap("OK")
        assertEquals(listOf(false), told)
        answerAddresses(home)
        ask()
        tap("Tambah Alamat Baru")
        tap("Nanti")
        tap("OK")
        assertTexts("Rumah") // the list again
    }

    @Test
    fun `a new address where the buyer is`() {
        signIn()
        answerAddresses()
        answerSchedules()
        backend.answer("GET buyer/geocode?latitude=3.6&longitude=98.7", """{"data":{"address":"Jl. Anggrek 2"}}""")
        ask()
        located()
        assertTexts("Apakah belanjaan akan diantarkan ke alamat tempat anda berada sekarang ?", "Jl. Anggrek 2", "Alamat Lain")
        tap("Ya")
        assertTexts("Alamat Baru", "Rumah", "Jl. Anggrek 2", "Jadikan alamat utama")
        type("", 0)
        tap("Simpan")
        assertTexts("Wajib diisi")
        type("Kantor", 0)
        type("Lantai 3", 2)
        backend.answer("POST buyer/delivery_addresses", """{"message":"destination: too far"}""", 422)
        tap("Simpan")
        assertTexts("destination: too far", "Kantor", "Lantai 3")
        rotate()
        assertTexts("Kantor", "Lantai 3")
        backend.answer("POST buyer/delivery_addresses", """{"data":${home.replace("Melati", "Anggrek")}}""")
        tap("Simpan")
        assertEquals(
            mapOf(
                "destination_longitude" to "98.7", "destination_latitude" to "3.6", "street_address" to "Jl. Anggrek 2",
                "street_address_note" to "Lantai 3", "label" to "Kantor", "main" to true,
            ),
            backend.requests.last { it.line == "POST buyer/delivery_addresses" }.body,
        )
        assertTexts("Jadwal Delivery", "Jl. Anggrek 1")
    }

    @Test
    fun `an edited address, picked on the map`() {
        signIn()
        answerAddresses(home)
        ask()
        tap("Ubah")
        located() // no address there
        assertTexts("Gagal mendeteksi lokasi anda saat ini !")
        tap("OK")
        assertEquals("pinGMAPSFragment", screen)
        assertEquals("3.6", argument("currentLatitude"))
        rotate()
        activity.navController.previousBackStackEntry!!.savedStateHandle["pin_gmaps_result"] =
            """{"formattedAddress":"Jl. Kenanga 3","lat":"3.7","lng":"98.8"}"""
        back()
        assertTexts("Ubah Alamat", "Rumah", "Jl. Kenanga 3", "Pagar hijau")
        backend.answer("PUT buyer/delivery_addresses/a1", """{"data":$home}""")
        tap("Batal")
        assertTexts("Tambah Alamat Baru")
        tap("Tutup")
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `leaving the map keeps the detected place`() {
        signIn()
        answerAddresses()
        backend.answer("GET buyer/geocode?latitude=3.6&longitude=98.7", """{"data":{"address":"Jl. Anggrek 2"}}""")
        ask()
        located()
        tap("Alamat Lain")
        assertEquals("pinGMAPSFragment", screen)
        back()
        assertTexts("Alamat Baru", "Jl. Anggrek 2")
    }

    @Test
    fun `signed out, Login opens`() {
        ask()
        assertEquals("loginFragment", screen)
        assertEquals(emptyList<Boolean>(), told)
    }

    @Test
    fun `changing and resetting the address of the header`() {
        signIn()
        answerAddresses(home)
        answerSchedules()
        ask()
        tap("Rumah")
        tap("Buka")
        tap("OK")
        tap("Jl. Melati 1")
        assertTrue(texts().any { it.startsWith("Alamat pengantaran yang anda tentukan berada di sekitar :") })
        assertTrue(texts().any { "Jl. Melati 1" in it })
        tap("Ubah")
        assertTexts("Tambah Alamat Baru")
        tap("Tutup")
        assertFalse(current.isSet)
    }

    @Test
    fun `an expired schedule`() {
        var closed = 0
        DeliveryFlow.alertExpired(activity.currentFragment()!!) { closed++ }
        assertTrue(texts().any { it.startsWith("Mak, jadwal pengantaran yang mamak pilih sudah kadaluarsa.") })
        tap("OK")
        assertEquals(1, closed)
        assertNoTexts("Jadwal Pengantaran Kadaluarsa")
    }
}
