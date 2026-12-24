package id.laukpauk.ui.recipe

import android.content.Intent
import id.laukpauk.R
import id.laukpauk.ScreenTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

class RecipeScreensTest : ScreenTest() {

    private val list = "GET buyer/recipes?limit=25"

    private fun recipes(vararg names: String, next: String = "") = names.joinToString(
        ",", """{"data":{"links":{"next":"$next"},"rows":[""", "]}}",
    ) { """{"id":"$it","name":"$it","description":"Makanan rumahan yang enak dan gampang dibuat"}""" }

    private val detail = """{"data":{"id":"r1","name":"Sayur Asem","description":"Segar",
        "instagram_link":"https://instagram.com/x","facebook_link":"",
        "guides":[{"instruction":" Rebus air "},{"instruction":" "},{"instruction":"Masukkan sayur"}],
        "items":[
          {"id":"i1","product_id":"a","product_name":"Jagung","product_ready_stock":true,"product_variant_id":"a2",
           "product_variant_stock_unit":"kg","quantity":2,"note":" manis "},
          {"id":"i2","product_id":"b","product_name":"Melinjo","product_ready_stock":false,"quantity":1},
          {"id":"i3","product_id":"c","product_name":"Asam","product_ready_stock":true,"quantity":1}]}}"""

    private fun openDetail() {
        backend.answer("GET buyer/recipes/r1", detail)
        backend.answer(
            "GET buyer/products/a",
            """{"data":{"variants":[{"id":"a1","stock_unit":"ons","selling_price":2000},
                {"id":"a2","stock_unit":"kg","selling_price":15000,"sale_price":12000}]}}""",
        )
        backend.answer("GET buyer/products/c", """{"data":{"variants":[]}}""")
        open(R.id.recipeDetailFragment, "recipeId" to "r1")
    }

    @Test
    fun `the list, a search and a recipe`() {
        backend.answer(list, recipes("Rendang", "Sayur Asem"))
        backend.answer("$list&q=asem", recipes("Sayur Asem"))
        open(R.id.recipeFragment)
        assertTrue(texts().containsAll(listOf("RENDANG", "SAYUR ASEM", "Makanan rumahan yang enak dan  .. read more")))
        type(" asem ")
        imeAction()
        assertFalse("RENDANG" in texts())
        rotate()
        assertTrue("SAYUR ASEM" in texts())
        assertFalse("RENDANG" in texts())
        tap("SAYUR ASEM")
        assertEquals("recipeDetailFragment", screen)
        assertEquals("Sayur Asem", argument("recipeId"))
        back()
        assertEquals(1, backend.lines.count { it == "$list&q=asem" })
    }

    @Test
    fun `no recipes, and a failure is told once`() {
        backend.answer(list, recipes())
        open(R.id.recipeFragment)
        assertTrue("Tidak Ada Resep" in texts())
        backend.answer("$list&q=x", """{"message":"Server sibuk"}""", 500)
        type("x")
        imeAction()
        assertTrue(texts().toString(), "Exception Occured" in texts())
        tap("OK")
        assertTrue("Tidak Ada Resep" in texts())
        backend.answer("$list&q=y", recipes("Rendang"))
        type("y")
        imeAction()
        assertTrue(texts().toString(), "RENDANG" in texts())
    }

    @Test
    fun `the detail with its steps and ingredients`() {
        openDetail()
        val expected = listOf(
            "Cara Masak", "Share Resep", "Sayur Asem", "Segar", "Cara Memasak :", "1. Rebus air\n2. Masukkan sayur",
            "Bahan - bahan yang diperlukan :",
            "1.", "JAGUNG", "kg", "2 Item", "Diperlukan 2 kg (manis)",
            "2.", "MELINJO", "Stok habis", "Diperlukan 1",
            "3.", "ASAM", "Tidak ada satuan", "Diperlukan 1",
        )
        assertEquals(expected, texts().filter { it in expected })
        assertFalse("Belanja Resep" in texts())
    }

    @Test
    fun `picking ingredients and putting them in the cart`() {
        openDetail()
        backend.answer("GET buyer/cart", """{"data":{"items":[]}}""")
        backend.answer("POST buyer/cart", """{"data":{"items":[]}}""")
        tap("kg")
        assertTrue(texts().toString(), texts().containsAll(listOf("Pilih Satuan", "ons - Rp. 2.000", "kg - Rp. 12.000")))
        tap("ons - Rp. 2.000")
        tap("2 Item")
        tap("3 Item")
        assertTrue(texts().toString(), texts().containsAll(listOf("Diorder 3 x ons @ Rp. 2.000", "Sub Total Rp. 6.000", "Total Belanja", "Rp. 6.000")))
        rotate()
        tap("Belanja Resep")
        assertTrue("Berhasil menambah resep item ke keranjang belanja !" in texts())
        val sent = backend.requests.last { it.line == "POST buyer/cart" }.body.toString()
        assertTrue(sent, "a1" in sent && "3" in sent)

        backend.offline("POST buyer/cart")
        tap("Belanja Resep")
        assertTrue("Belanja Resep" in texts())
    }

    @Test
    fun `links and sharing`() {
        openDetail()
        tap("Cara Masak")
        assertEquals("https://instagram.com/x", shadowOf(activity).nextStartedActivity.dataString)
        tap("Share Resep")
        val chooser = shadowOf(activity).nextStartedActivity
        @Suppress("DEPRECATION")
        val share = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals("Belanja Resep SAYUR ASEM", share.getStringExtra(Intent.EXTRA_SUBJECT))
    }

    @Test
    fun `a recipe that isn't there`() {
        backend.answer("GET buyer/recipes/r1", "{}", 404)
        open(R.id.recipeDetailFragment, "recipeId" to "r1")
        assertTrue("Detail Resep tidak Ditemukan !" in texts())
    }
}
