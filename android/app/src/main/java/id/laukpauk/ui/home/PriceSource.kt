package id.laukpauk.ui.home

import id.laukpauk.data.Resource
import id.laukpauk.data.model.home.LowestPrice

/** Loads the lowest price of a product tile (`HomeRepository::getLowestPrice`). */
fun interface PriceSource {
    suspend fun load(productId: String?): Resource<LowestPrice>
}
