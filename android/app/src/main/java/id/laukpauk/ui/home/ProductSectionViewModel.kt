package id.laukpauk.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.delivery.DeliverySelection
import id.laukpauk.data.repository.DeliveryRepository
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The first products of the product list. Loads them again whenever the delivery selection changes. */
class ProductSectionViewModel(home: HomeRepository, delivery: DeliveryRepository) : ViewModel() {

    val products = Reloader(viewModelScope) { home.getProduct() }

    init {
        viewModelScope.launch {
            delivery.selection().asFlow().map { key(it) }.distinctUntilChanged().collect { products.load() }
        }
    }

    private fun key(selection: DeliverySelection?): List<String?>? =
        selection?.takeIf { it.isSet }?.let { listOf(it.latitude, it.longitude, it.deliveryScheduleCode) }
}
