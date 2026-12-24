package id.laukpauk.data.repository

import id.laukpauk.data.model.recipe.BuyerRecipeResponses
import id.laukpauk.data.remote.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `GET buyer/recipes` (the Resep screen's pages) and `GET buyer/recipes/:id` (the detail). */
class BuyerRecipesTest {

    @Test
    fun pageHasTheRecipesAndTheNextUrl() {
        val json = """{"status_code":200,"data":{"links":{"next":"https://sadia.id/v1/buyer/recipes?limit=25&page=2"},
        "info":{"limit":25,"page":1,"pages":2,"total":30},"rows":[{"id":"r1","record_status":1,
        "photo":"r1.jpg","photo_url":"https://sadia.id/photos/r1.jpg","name":"Sayur Asem","deleted_name":null,
        "description":"Segar","instagram_link":"https://instagram.com/p/x",
        "facebook_link":"","created_at":"2026-11-25T21:00:00+07:00"}]}}"""
        val page = RecipeRepository.page(parseJson<BuyerRecipeResponses.Page>(json))
        assertEquals(1, page.items.size)
        assertEquals("https://sadia.id/v1/buyer/recipes?limit=25&page=2", page.next)
        val r = page.items[0]
        assertEquals("r1", r.id)
        assertEquals("Sayur Asem", r.name)
        assertEquals("https://sadia.id/photos/r1.jpg", r.photo)
        assertEquals("Segar", r.description)
        assertEquals("https://instagram.com/p/x", r.instagramLink)
        assertEquals("", r.facebookLink)
    }

    @Test
    fun lastPageHasNoNext() {
        val page = RecipeRepository.page(parseJson<BuyerRecipeResponses.Page>(
            """{"data":{"links":{"next":""},"rows":[]}}""",
        ))
        assertEquals(0, page.items.size)
        assertNull(page.next)
        assertEquals(0, RecipeRepository.page(null).items.size)
    }

    @Test
    fun detailHasTheGuidesAndItems() {
        val json = """{"status_code":200,"data":{"id":"r1","record_status":1,"photo":"r1.jpg",
        "name":"Sayur Asem","description":"Segar","instagram_link":"","facebook_link":"",
        "guides":[{"id":"g1","record_status":1,"recipe_id":"r1","instruction":"Rebus air"}],
        "items":[{"id":"i1","record_status":1,"recipe_id":"r1","product_id":"p1",
        "product_name":"Asam Jawa","product_photo":"p1.jpg",
                "product_photo_url":"https://api.laukpauk.id/images/p1.jpg","product_ready_stock":true,
        "product_variant_id":"v1","product_variant_stock_unit":"gram","quantity":2,
        "note":"secukupnya"}]}}"""
        val r = parseJson<BuyerRecipeResponses.One>(json).data!!
        assertEquals("Sayur Asem", r.name)
        assertEquals(1, r.guides!!.size)
        assertEquals("Rebus air", r.guides!![0]!!.instruction)
        val item = r.items!![0]!!
        assertEquals("p1", item.productId)
        assertEquals("Asam Jawa", item.productName)
        // the photo to show is product_photo_url, not the stored file name
        assertEquals("https://api.laukpauk.id/images/p1.jpg", item.productPhoto)
        assertEquals(true, item.productReadyStock)
        assertEquals("v1", item.productVariantId)
        assertEquals("gram", item.productVariantStockUnit)
        assertEquals(2, item.quantity)
        assertEquals("secukupnya", item.note)
    }
}
