package id.laukpauk.ui.recipe

import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.data.model.recipe.BuyerRecipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The recipe detail's guide text and the variant an ingredient starts with. */
class RecipeDetailViewModelTest {

    private fun guide(text: String?) = BuyerRecipe.Guide().apply { instruction = text }

    private fun variant(id: String) = BuyerProductVariant().apply { this.id = id }

    @Test
    fun `guides are numbered, skipping blanks`() {
        assertEquals(
            "1. Rebus air\n2. Masukkan sayur",
            RecipeDetailViewModel.guidesText(listOf(guide(" Rebus air "), guide(" "), null, guide("Masukkan sayur"))),
        )
        assertEquals("", RecipeDetailViewModel.guidesText(null))
    }

    @Test
    fun `an ingredient starts with the recipe's variant, else the first`() {
        val variants = listOf(variant("v1"), variant("v2"))
        assertEquals("v2", RecipeDetailViewModel.recipeVariant(variants, "v2")?.id)
        assertEquals("v1", RecipeDetailViewModel.recipeVariant(variants, "gone")?.id)
        assertNull(RecipeDetailViewModel.recipeVariant(emptyList(), "v1"))
    }
}
