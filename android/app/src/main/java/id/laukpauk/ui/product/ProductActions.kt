package id.laukpauk.ui.product

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer

/** What tapping a product does in every product list. */
object ProductActions {

    /** Guards against opening two sheets while a request is running. */
    private var isBusy = false

    /** Opens the product detail (`GET buyer/products/:id`), which shows packs (paket) too. */
    @JvmStatic
    fun open(fragment: Fragment, productId: String?) {
        val args = Bundle().apply { putString("productId", productId) }
        fragment.findNavController().navigate(R.id.productDetailFragment, args)
    }

    /** Opens the "Pilihan Satuan" sheet of a product ([ProductUnitSheet]), loaded with `GET buyer/products/:id`. */
    fun buy(fragment: Fragment, productId: String?) {
        if (!fragment.isAdded || isBusy) {
            return
        }
        isBusy = true
        AppContainer.from(fragment.requireContext()).productRepository.loadUnitSheetData(productId) { result ->
            isBusy = false
            val data = result.data
            if (fragment.isAdded && data != null) {
                ProductUnitSheet.show(fragment, data.product)
            }
        }
    }
}
