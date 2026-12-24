package id.laukpauk.ui.home

import id.laukpauk.data.model.home.LowestPrice
import id.laukpauk.data.repository.BaseRepository.ResultCallback

/** Loads the lowest price of a product tile (`HomeRepository::getLowestPrice`). */
fun interface PriceSource {
    fun load(productId: String?, callback: ResultCallback<LowestPrice>)
}
