package id.laukpauk.data.model.recipe

import com.squareup.moshi.JsonClass

/** Envelopes of `GET buyer/recipes` (page-based (`data.links`, `data.info`), rows in `data.rows`) and `GET buyer/recipes/:id`. */
object BuyerRecipeResponses {
    /** `GET buyer/recipes/:id`: the recipe with its guides and items, in `data`. */
    @JsonClass(generateAdapter = true)
    class One {
        var data: BuyerRecipe? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        var data: PageData? = null
    }

    @JsonClass(generateAdapter = true)
    class PageData {
        var links: Links? = null
        var rows: List<BuyerRecipe?>? = null
    }

    @JsonClass(generateAdapter = true)
    class Links {
        /** Full URL of the next page; "" on the last page. */
        var next: String? = null
    }
}
