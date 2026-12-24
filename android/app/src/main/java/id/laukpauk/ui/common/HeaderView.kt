package id.laukpauk.ui.common

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.delivery.DeliverySelection
import id.laukpauk.databinding.ViewHomeHeaderBinding
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.delivery.DeliveryFlow

/**
 * The buyer header of the XML screens: "Diantarin ke mana ?" + address (shown when a delivery selection is set; tap =
 * DeliveryFlow.change), a search field (tap = searchFragment), cart and bell buttons with badges.
 * Use it in a layout as `<id.laukpauk.ui.common.HeaderView android:id="@+id/header" .../>`. [BuyerHeader] is its
 * Compose version.
 */
class HeaderView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {

    private val binding: ViewHomeHeaderBinding

    init {
        orientation = VERTICAL
        binding = ViewHomeHeaderBinding.inflate(LayoutInflater.from(context), this, true)
    }

    /** Binds the header to a screen: observes the badges/address with the owner's view lifecycle. */
    fun bind(owner: Fragment) {
        val c = AppContainer.from(context)
        val lifecycle = owner.viewLifecycleOwner

        c.deliveryRepository.selection().observe(lifecycle) { showSelection(it) }
        c.cartRepository.cartCount().observe(lifecycle) { showBadge(binding.cartBadge, it) }
        c.notificationRepository.unreadCount().observe(lifecycle) { showBadge(binding.bellBadge, it) }
        c.cartRepository.refreshCartCount()
        c.notificationRepository.refreshUnreadCount()

        binding.address.setOnClickListener { DeliveryFlow.change(owner, null) }
        binding.searchField.setOnClickListener { owner.findNavController().navigate(R.id.searchFragment) }
        binding.cartButton.setOnClickListener { owner.findNavController().navigate(R.id.cartFragment) }
        binding.bellButton.setOnClickListener { owner.findNavController().navigate(R.id.notificationFragment) }
    }

    private fun showSelection(selection: DeliverySelection?) {
        binding.deliveryRow.isVisible = selection != null && selection.isSet
        val address = selection?.address.orEmpty()
        binding.address.text = if (address.length >= ADDRESS_MAX) {
            context.getString(R.string.home_address_continue, address.take(ADDRESS_MAX))
        } else {
            address
        }
    }

    private fun showBadge(badge: TextView, count: Int?) {
        val n = count ?: 0
        badge.text = if (n >= 10) context.getString(R.string.home_badge_9plus) else n.toString()
        badge.isVisible = n > 0 // no badge when there is nothing to count
    }
}
