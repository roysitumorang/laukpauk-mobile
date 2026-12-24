package id.laukpauk.ui.product

import id.laukpauk.ui.nav.ScreenHost
import kotlinx.coroutines.launch

/** Guards against opening two sheets while a request is running. */
private var isBusy = false

/** "Beli" of a product list: the "Pilihan Satuan" sheet of the product, loaded with `GET buyer/products/:id`. */
internal fun ScreenHost.buyProduct(productId: String?) {
    if (isBusy) {
        return
    }
    isBusy = true
    scope.launch {
        val product = try {
            container.productRepository.getBuyerProduct(productId).data
        } finally {
            isBusy = false
        }
        if (isShown) {
            showUnitSheet(product)
        }
    }
}
