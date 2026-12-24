package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import id.laukpauk.data.Resource
import id.laukpauk.data.model.cart.BuyerCart
import id.laukpauk.data.remote.CartApi

/**
 * The shopping cart: its lines, the header's cart badge and the clean-up after an order. Used by the cart screens, the
 * header, the product buy sheet, checkout and the recipes.
 */
class CartRepository(deps: RepositoryDeps, private val delivery: DeliveryRepository) : BaseRepository(deps) {

    private val api: CartApi = api(CartApi::class.java)
    private val cartCount = MutableLiveData(0)

    /** Number of items in the cart (header badge). */
    fun cartCount(): LiveData<Int> = cartCount

    /** Reloads [cartCount]: the total quantity of `GET buyer/cart`; 0 when signed out or on failure. */
    fun refreshCartCount() {
        if (authToken().isEmpty()) {
            cartCount.value = 0
            return
        }
        enqueue(api.buyerCart(), { it?.data }) { r -> setCount(r.data) }
    }

    private fun setCount(cart: BuyerCart?) {
        cartCount.value = (cart?.quantity ?: 0L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * The signed-in buyer's cart (`GET buyer/cart`) with each item's product and price; an empty cart when signed out
     * (buyers add to the cart only after logging in). Also updates the header badge.
     */
    fun buyerCart(): LiveData<Resource<BuyerCart>> {
        if (authToken().isEmpty()) {
            cartCount.value = 0
            return MutableLiveData(Resource.success(BuyerCart()))
        }
        val live = MutableLiveData<Resource<BuyerCart>>(Resource.loading())
        enqueue(api.buyerCart(), { it?.data }) { r ->
            if (r.isSuccess) {
                setCount(r.data)
            }
            live.value = if (r.isSuccess && r.data == null) Resource.success(BuyerCart()) else r
        }
        return live
    }

    /**
     * Adds [quantity] of a product variant to the signed-in buyer's cart. `POST buyer/cart` replaces the whole cart,
     * so the current cart is read first (`GET buyer/cart`) and sent back with the variant's quantity increased (or
     * the variant appended). On success the header badge shows the cart's total quantity.
     */
    fun addVariant(variantId: String?, quantity: Long, callback: ResultCallback<BuyerCart>) {
        updateCart(callback) { cart -> cartBody(cart, variantId, quantity) }
    }

    /** Adds several variants at once (`variantId -> quantity`); one read-then-save. */
    fun addVariants(quantities: Map<String, Long>, callback: ResultCallback<BuyerCart>) {
        updateCart(callback) { cart -> cartBody(cart, quantities, null) }
    }

    /**
     * Same as [addVariants], and a variant not in the cart yet gets its note from [notes] (`variantId -> note`); one
     * already in the cart keeps its own, or takes the given one when it has none. Sent with `skip_unavailable`: the
     * variants that are gone or out of stock are left out and listed in the saved cart's
     * [BuyerCart.skippedProductVariantIds], instead of failing the save.
     */
    fun addAvailableVariants(
        quantities: Map<String, Long>,
        notes: Map<String, String?>,
        callback: ResultCallback<BuyerCart>,
    ) {
        updateCart(callback) { cart -> cartBody(cart, quantities, notes) + ("skip_unavailable" to true) }
    }

    /** Sets a variant's quantity in the cart; 0 removes it. Same read-then-save as [addVariant]. */
    fun setVariantQuantity(variantId: String?, quantity: Long, callback: ResultCallback<BuyerCart>) {
        updateCart(callback) { cart -> quantityBody(cart, variantId, quantity) }
    }

    /** Sets an item's note ("Catatan Tambahan"); an empty note removes it. Same read-then-save. */
    fun setVariantNote(variantId: String?, note: String?, callback: ResultCallback<BuyerCart>) {
        updateCart(callback) { cart -> noteBody(cart, variantId, note) }
    }

    /** Empties the buyer's cart (`POST buyer/cart` with no items). */
    fun clearBuyerCart(callback: ResultCallback<BuyerCart>) {
        updateCart(callback) { cart -> requestBody(cart, emptyList()) }
    }

    /** `GET buyer/cart`, then `POST buyer/cart` with the changed items; updates the badge on success. */
    private fun updateCart(callback: ResultCallback<BuyerCart>, change: (BuyerCart?) -> Map<String, Any?>) {
        enqueue(api.buyerCart(), { it?.data }) { current ->
            if (!current.isSuccess) {
                callback.onResult(current)
                return@enqueue
            }
            enqueue(api.saveBuyerCart(change(current.data)), { it?.data }) { saved ->
                if (saved.isSuccess) {
                    setCount(saved.data)
                }
                callback.onResult(saved)
            }
        }
    }

    /**
     * After an order: clears the used voucher and the saved and copied delivery selection, and refreshes the cart
     * count. The buyer's cart is not touched here: creating a transaction empties it on the backend, and "Kosongkan
     * keranjang" empties it with [clearBuyerCart]. SUCCESS(true) when done.
     */
    fun clearTransactionSession(callback: ResultCallback<Boolean>) {
        session.clearUsedVoucher()
        delivery.clear()
        delivery.clearCopied()
        refreshCartCount()
        callback.onResult(Resource.success(true))
    }

    /** An item of the cart as it is sent back. */
    private data class Line(val variantId: String?, val quantity: Long, val note: String?)

    companion object {

        /** The `POST buyer/cart` body: the cart's items with [quantity] more of [variantId]. */
        internal fun cartBody(cart: BuyerCart?, variantId: String?, quantity: Long): Map<String, Any?> {
            val lines = linesOf(cart)
            if (lines.none { it.variantId == variantId }) {
                return requestBody(cart, lines + Line(variantId, quantity, null))
            }
            return requestBody(
                cart,
                lines.map { if (it.variantId == variantId) it.copy(quantity = it.quantity + quantity) else it },
            )
        }

        /**
         * The `POST buyer/cart` body: the cart's items with each variant's quantity added (new ones appended), and
         * [notes] (null = none) for the added variants without a note.
         */
        internal fun cartBody(
            cart: BuyerCart?,
            quantities: Map<String, Long>,
            notes: Map<String, String?>?,
        ): Map<String, Any?> {
            val lines = linesOf(cart)
            val kept = lines.map { line ->
                val more = quantities[line.variantId] ?: return@map line
                val note = if (line.note.isNullOrBlank() && notes != null) notes[line.variantId] else line.note
                line.copy(quantity = line.quantity + more, note = note)
            }
            val present = lines.map { it.variantId }.toSet()
            val added = quantities.filter { (id, quantity) -> id !in present && quantity > 0 }
                .map { (id, quantity) -> Line(id, quantity, notes?.get(id)) }
            return requestBody(cart, kept + added)
        }

        /** The `POST buyer/cart` body with [variantId] at [quantity]; left out when 0 or less. */
        internal fun quantityBody(cart: BuyerCart?, variantId: String?, quantity: Long): Map<String, Any?> =
            requestBody(
                cart,
                linesOf(cart).map { if (it.variantId == variantId) it.copy(quantity = quantity) else it }
                    .filter { it.quantity > 0 },
            )

        /** The `POST buyer/cart` body with [variantId]'s note set to [note] (trimmed). */
        internal fun noteBody(cart: BuyerCart?, variantId: String?, note: String?): Map<String, Any?> =
            requestBody(
                cart,
                linesOf(cart).map { if (it.variantId == variantId) it.copy(note = note?.trim()) else it },
            )

        /** The cart's items that can be sent back (a variant id and a positive quantity). */
        private fun linesOf(cart: BuyerCart?): List<Line> = cart?.items.orEmpty().filterNotNull()
            .filter { it.productVariantId != null && it.quantity > 0 }
            .map { Line(it.productVariantId, it.quantity, it.note) }

        /**
         * `{"id": <cart id, left out while all zeros>, "items": [...]}`. Every item carries its note: the saved cart
         * takes the items exactly as sent.
         */
        private fun requestBody(cart: BuyerCart?, lines: List<Line>): Map<String, Any?> = buildMap {
            val id = cart?.id
            if (!id.isNullOrEmpty() && id.any { it != '0' && it != '-' }) {
                put("id", id)
            }
            put("items", lines.map {
                mapOf("product_variant_id" to it.variantId, "quantity" to it.quantity, "note" to it.note.orEmpty())
            })
        }
    }
}
