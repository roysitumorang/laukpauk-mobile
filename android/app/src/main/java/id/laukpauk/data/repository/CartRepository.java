package id.laukpauk.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.cart.BuyerCart;
import id.laukpauk.data.model.cart.BuyerCartItem;
import id.laukpauk.data.model.cart.CartResponses;
import id.laukpauk.data.remote.CartApi;

/**
 * The shopping cart (legacy CheckoutModel cart parts, HeaderModel.getCartQuantity,
 * TransaksiModel.removeTransactionSession, AppState.jumlahCart).
 *
 * The first block of public methods is a CONTRACT used by other slices (header badge, product buy sheet,
 * checkout, payment results); the rest serves the cart screens.
 */
public class CartRepository extends BaseRepository {

    private final CartApi api;
    private final DeliveryRepository delivery;
    private final MutableLiveData<Integer> cartCount = new MutableLiveData<>(0);

    public CartRepository(RepositoryDeps deps, DeliveryRepository delivery) {
        super(deps);
        this.api = api(CartApi.class);
        this.delivery = delivery;
    }

    /** Number of items in the cart (header badge). */
    public LiveData<Integer> cartCount() {
        return cartCount;
    }

    /** Reloads {@link #cartCount()}: the total quantity of {@code GET buyer/cart}; 0 when signed out or on failure. */
    public void refreshCartCount() {
        if (authToken().isEmpty()) {
            cartCount.setValue(0);
            return;
        }
        enqueue(api.buyerCart(), CartRepository::cartOf, r -> setCount(r.isSuccess() ? r.data : null));
    }

    private void setCount(@Nullable BuyerCart cart) {
        cartCount.setValue(cart == null ? 0 : (int) Math.min(Integer.MAX_VALUE, Math.max(0, cart.quantity)));
    }

    @Nullable
    private static BuyerCart cartOf(@Nullable CartResponses.BuyerCartEnvelope body) {
        return body == null ? null : body.data;
    }

    /**
     * The signed-in buyer's cart ({@code GET buyer/cart}) with each item's product and price; an empty cart when
     * signed out (buyers add to the cart only after logging in). Also updates the header badge.
     */
    public LiveData<Resource<BuyerCart>> buyerCart() {
        if (authToken().isEmpty()) {
            cartCount.setValue(0);
            return new MutableLiveData<>(Resource.success(new BuyerCart()));
        }
        MutableLiveData<Resource<BuyerCart>> live = new MutableLiveData<>(Resource.loading());
        enqueue(api.buyerCart(), CartRepository::cartOf, r -> {
            if (r.isSuccess()) {
                setCount(r.data);
            }
            live.setValue(r.isSuccess() && r.data == null ? Resource.success(new BuyerCart()) : r);
        });
        return live;
    }

    /**
     * Adds {@code quantity} of a product variant to the signed-in buyer's cart. {@code POST buyer/cart} replaces
     * the whole cart, so the current cart is read first ({@code GET buyer/cart}) and sent back with the variant's
     * quantity increased (or the variant appended). On success the header badge shows the cart's total quantity.
     */
    public void addVariant(String variantId, long quantity, ResultCallback<BuyerCart> callback) {
        updateCart(cart -> cartBody(cart, variantId, quantity), callback);
    }

    /** Adds several variants at once ({@code variantId -> quantity}); one read-then-save. */
    public void addVariants(Map<String, Long> quantities, ResultCallback<BuyerCart> callback) {
        updateCart(cart -> cartBody(cart, quantities, null), callback);
    }

    /**
     * Same as {@link #addVariants}, and a variant not in the cart yet gets its note from {@code notes}
     * ({@code variantId -> note}); one already in the cart keeps its own, or takes the given one when it has none.
     * Sent with {@code skip_unavailable}: the variants that are gone or out of stock are left out and listed in the
     * saved cart's {@link BuyerCart#skippedProductVariantIds}, instead of failing the save.
     */
    public void addAvailableVariants(Map<String, Long> quantities, Map<String, String> notes,
                                     ResultCallback<BuyerCart> callback) {
        updateCart(cart -> {
            Map<String, Object> body = cartBody(cart, quantities, notes);
            body.put("skip_unavailable", true);
            return body;
        }, callback);
    }

    /** Sets a variant's quantity in the cart; 0 removes it. Same read-then-save as {@link #addVariant}. */
    public void setVariantQuantity(String variantId, long quantity, ResultCallback<BuyerCart> callback) {
        updateCart(cart -> quantityBody(cart, variantId, quantity), callback);
    }

    /** Sets an item's note ("Catatan Tambahan"); an empty note removes it. Same read-then-save. */
    public void setVariantNote(String variantId, String note, ResultCallback<BuyerCart> callback) {
        updateCart(cart -> noteBody(cart, variantId, note), callback);
    }

    /** Empties the buyer's cart ({@code POST buyer/cart} with no items). */
    public void clearBuyerCart(ResultCallback<BuyerCart> callback) {
        updateCart(cart -> body(cart, new ArrayList<Map<String, Object>>()), callback);
    }

    private interface CartChange {
        Map<String, Object> body(@Nullable BuyerCart current);
    }

    /** {@code GET buyer/cart}, then {@code POST buyer/cart} with the changed items; updates the badge on success. */
    private void updateCart(CartChange change, ResultCallback<BuyerCart> callback) {
        enqueue(api.buyerCart(), CartRepository::cartOf, current -> {
            if (!current.isSuccess()) {
                callback.onResult(Resource.<BuyerCart>error(current.message, current.code));
                return;
            }
            enqueue(api.saveBuyerCart(change.body(current.data)), CartRepository::cartOf, saved -> {
                if (saved.isSuccess()) {
                    setCount(saved.data);
                }
                callback.onResult(saved);
            });
        });
    }

    /** The {@code POST buyer/cart} body: the cart's items with {@code quantity} more of {@code variantId}. */
    static Map<String, Object> cartBody(@Nullable BuyerCart cart, String variantId, long quantity) {
        List<Map<String, Object>> items = new ArrayList<>();
        boolean found = false;
        for (BuyerCartItem item : itemsOf(cart)) {
            long q = item.quantity;
            if (item.productVariantId.equals(variantId)) {
                q += quantity;
                found = true;
            }
            items.add(row(item.productVariantId, q, item.note));
        }
        if (!found) {
            items.add(row(variantId, quantity, null));
        }
        return body(cart, items);
    }

    /**
     * The {@code POST buyer/cart} body: the cart's items with each variant's quantity added (new ones appended), and
     * {@code notes} (null = none) for the added variants without a note.
     */
    static Map<String, Object> cartBody(@Nullable BuyerCart cart, Map<String, Long> quantities,
                                        @Nullable Map<String, String> notes) {
        List<Map<String, Object>> items = new ArrayList<>();
        java.util.Set<String> added = new java.util.HashSet<>();
        for (BuyerCartItem item : itemsOf(cart)) {
            long q = item.quantity;
            Long more = quantities.get(item.productVariantId);
            if (more != null) {
                q += more;
                added.add(item.productVariantId);
            }
            String note = item.note;
            if (more != null && (note == null || note.trim().isEmpty()) && notes != null) {
                note = notes.get(item.productVariantId);
            }
            items.add(row(item.productVariantId, q, note));
        }
        for (Map.Entry<String, Long> e : quantities.entrySet()) {
            if (!added.contains(e.getKey()) && e.getValue() != null && e.getValue() > 0) {
                items.add(row(e.getKey(), e.getValue(), notes == null ? null : notes.get(e.getKey())));
            }
        }
        return body(cart, items);
    }

    /** The {@code POST buyer/cart} body with {@code variantId} at {@code quantity}; left out when 0 or less. */
    static Map<String, Object> quantityBody(@Nullable BuyerCart cart, String variantId, long quantity) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (BuyerCartItem item : itemsOf(cart)) {
            long q = item.productVariantId.equals(variantId) ? quantity : item.quantity;
            if (q > 0) {
                items.add(row(item.productVariantId, q, item.note));
            }
        }
        return body(cart, items);
    }

    /** The {@code POST buyer/cart} body with {@code variantId}'s note set to {@code note} (trimmed). */
    static Map<String, Object> noteBody(@Nullable BuyerCart cart, String variantId, @Nullable String note) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (BuyerCartItem item : itemsOf(cart)) {
            String n = item.productVariantId.equals(variantId) ? (note == null ? "" : note.trim()) : item.note;
            items.add(row(item.productVariantId, item.quantity, n));
        }
        return body(cart, items);
    }

    /** The cart's items that can be sent back (a variant id and a positive quantity). */
    private static List<BuyerCartItem> itemsOf(@Nullable BuyerCart cart) {
        List<BuyerCartItem> list = new ArrayList<>();
        if (cart != null && cart.items != null) {
            for (BuyerCartItem item : cart.items) {
                if (item != null && item.productVariantId != null && item.quantity > 0) {
                    list.add(item);
                }
            }
        }
        return list;
    }

    /** One item of the body. Every item carries its note: the saved cart takes the items exactly as sent. */
    private static Map<String, Object> row(String variantId, long quantity, @Nullable String note) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("product_variant_id", variantId);
        row.put("quantity", quantity);
        row.put("note", note == null ? "" : note);
        return row;
    }

    /** {@code {"id": <cart id, left out while all zeros>, "items": [...]}}. */
    private static Map<String, Object> body(@Nullable BuyerCart cart, List<Map<String, Object>> items) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (cart != null && cart.id != null && !cart.id.isEmpty() && !cart.id.matches("[0-]+")) {
            body.put("id", cart.id);
        }
        body.put("items", items);
        return body;
    }

    /**
     * Legacy TransaksiModel.removeTransactionSession(): clears the cart code, the used voucher and the saved and
     * copied delivery selection, and refreshes the cart count. The buyer's cart is not touched here: creating a
     * transaction empties it on the backend, and "Kosongkan keranjang" empties it with {@link #clearBuyerCart}.
     * SUCCESS(true) when done.
     */
    public void clearTransactionSession(ResultCallback<Boolean> callback) {
        session.clearCartCode();
        session.clearUsedVoucher();
        delivery.clear();
        delivery.clearCopied();
        refreshCartCount();
        callback.onResult(Resource.success(true));
    }
}
