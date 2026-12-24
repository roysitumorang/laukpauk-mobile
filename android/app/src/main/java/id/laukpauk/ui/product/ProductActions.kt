package id.laukpauk.ui.product

import id.laukpauk.ui.nav.ScreenHost

/** Guards against opening two sheets while a request is running. */
private var isBusy = false

/** "Beli" of a product list: the "Pilihan Satuan" sheet of the product, loaded with `GET buyer/products/:id`. */
internal fun ScreenHost.buyProduct(productId: String?) {
    if (isBusy) {
        return
    }
    isBusy = true
    container.productRepository.loadUnitSheetData(productId) { result ->
        isBusy = false
        val data = result.data
        if (isShown && data != null) {
            showUnitSheet(data.product)
        }
    }
}
