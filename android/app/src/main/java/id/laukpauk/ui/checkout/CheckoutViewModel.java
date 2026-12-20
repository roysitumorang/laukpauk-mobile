package id.laukpauk.ui.checkout;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;


import java.util.LinkedHashMap;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.checkout.CheckoutInit;
import id.laukpauk.data.model.promotion.BuyerPromotion;
import id.laukpauk.data.model.checkout.ShippingSchedule;
import id.laukpauk.data.model.voucher.Voucher;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.data.model.payment.PaymentChannel;
import id.laukpauk.data.repository.CheckoutRepository;
import id.laukpauk.data.repository.PaymentRepository;

/**
 * State of the whole Checkout screen and of the payment sheets: loaded data, form, voucher, points, promo code,
 * totals and the order.
 */
public class CheckoutViewModel extends ViewModel {

    public static final int PHASE_LOADING = 0;
    public static final int PHASE_READY = 1;
    public static final int PHASE_INCOMPLETE = 2;

    /** Redirect code (besides CheckoutRepository.STEP_*): the cart's total is 0 (nothing to check out). */
    public static final int REDIRECT_NOT_ENOUGH = 100;

    /** Result of placing an order. */
    /** The answer of {@code POST buyer/transactions}: the new transaction, or the backend's reason. */
    public static final class OrderOutcome {
        @Nullable public final BuyerTransaction transaction;
        @Nullable public final String message;

        OrderOutcome(@Nullable BuyerTransaction transaction, @Nullable String message) {
            this.transaction = transaction;
            this.message = message;
        }
    }

    private final CheckoutRepository checkout;
    private final PaymentRepository payment;

    private final MutableLiveData<Integer> phase = new MutableLiveData<>(PHASE_LOADING);
    private final MutableLiveData<Event<Integer>> redirect = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> formLoaded = new MutableLiveData<>();
    private final MutableLiveData<CheckoutSummary> summary = new MutableLiveData<>();
    private final MutableLiveData<ShippingSchedule> schedule = new MutableLiveData<>();
    private final MutableLiveData<Boolean> orderBusy = new MutableLiveData<>(false);
    private final MutableLiveData<Event<OrderOutcome>> orderResult = new MutableLiveData<>();
    private LiveData<Resource<List<PaymentChannel>>> channels;
    private long channelsAmount;

    private boolean started;
    private CheckoutInit init;
    private String name = "", phone = "", address = "", note = "";
    private Voucher usedVoucher;
    private final MutableLiveData<Event<Voucher>> voucherRejected = new MutableLiveData<>();
    private String statusVoucher;
    private boolean pointUsed;
    private String promoCode = "";
    /** One of {@code CheckoutSummary.PROMO_*}. */
    private int promoCodeState = CheckoutSummary.PROMO_NONE;
    /** The backend's message when the check failed for another reason than 404. */
    @Nullable private String promoCodeMessage;
    /** The promotion of the typed code, while it is valid. */
    private BuyerPromotion promotion;
    private int promoSeq;

    public CheckoutViewModel(CheckoutRepository checkout, PaymentRepository payment) {
        this.checkout = checkout;
        this.payment = payment;
    }

    public LiveData<Integer> phase() {
        return phase;
    }

    public LiveData<Event<Integer>> redirect() {
        return redirect;
    }

    /** The form fields were filled from the server: copy them into the inputs. */
    public LiveData<Event<Boolean>> formLoaded() {
        return formLoaded;
    }


    public LiveData<CheckoutSummary> summary() {
        return summary;
    }

    public LiveData<ShippingSchedule> schedule() {
        return schedule;
    }

    public LiveData<Boolean> orderBusy() {
        return orderBusy;
    }

    public LiveData<Event<OrderOutcome>> orderResult() {
        return orderResult;
    }

    // ------------------------------------------------------------------ loading

    /** Loads once (survives rotation); a redirect resets it so coming back loads again. */
    public void start() {
        if (!started) {
            started = true;
            load();
        }
    }

    public void refresh() {
        load();
    }

    private void load() {
        phase.setValue(PHASE_LOADING);
        checkout.checkPrerequisites(res -> {
            int step = res.data != null ? res.data : CheckoutRepository.STEP_OK;
            if (step != CheckoutRepository.STEP_OK) {
                started = false;
                redirect.setValue(new Event<>(step));
                return;
            }
            checkout.loadInit(r -> {
                CheckoutInit d = r.data;
                if (d == null) {
                    return;
                }
                if (!d.enough) {
                    started = false;
                    redirect.setValue(new Event<>(REDIRECT_NOT_ENOUGH));
                    return;
                }
                if (!d.complete) {
                    phase.setValue(PHASE_INCOMPLETE); // the loading view stays
                    return;
                }
                init = d;
                name = d.name;
                phone = d.phoneNumber;
                address = d.address;
                reloadSchedule();
                formLoaded.setValue(new Event<>(true));
                recompute();
                phase.setValue(PHASE_READY);
            });
        });
    }

    /** Re-reads the saved delivery schedule (after the delivery selection changed). */
    public void reloadSchedule() {
        schedule.setValue(checkout.savedSchedule());
    }

    // ------------------------------------------------------------------ form / options

    public String name() {
        return name;
    }

    public String phone() {
        return phone;
    }

    public String address() {
        return address;
    }

    public String note() {
        return note;
    }

    public void setName(String v) {
        name = v;
        recompute();
    }

    public void setPhone(String v) {
        phone = v;
        recompute();
    }

    public void setNote(String v) {
        note = v;
        recompute();
    }

    /** Points and a voucher exclude each other (the backend applies the points first and then ignores the voucher). */
    public void setPointUsed(boolean used) {
        pointUsed = used;
        if (used && usedVoucher != null) {
            checkout.clearUsedVoucher();
            usedVoucher = null;
        }
        recompute();
    }

    /** A voucher whose minimum_purchase the shopping cost does not reach (shown as a dialog). */
    public LiveData<Event<Voucher>> voucherRejected() {
        return voucherRejected;
    }

    public void removeVoucher() {
        checkout.clearUsedVoucher();
        usedVoucher = null;
        statusVoucher = null;
        recompute();
    }

    /** The vouchers usable for the cart grand total (the shopping total). */
    public LiveData<Resource<List<Voucher>>> vouchers() {
        return checkout.getVouchers(init != null ? init.shoppingTotal : 0);
    }

    /**
     * What the cart items a voucher applies to cost (its excluded products' items left out): what counts toward its
     * minimum purchase and caps a shopping cost discount.
     */
    public long eligibleShoppingCost(Voucher voucher) {
        return init == null ? 0 : voucher.eligibleShoppingCost(init.cartItems, init.shoppingTotal);
    }

    /** A voucher was picked in the sheet: used when the items it applies to reach its minimum_purchase. */
    public void chooseVoucher(final Voucher voucher) {
        long eligible = eligibleShoppingCost(voucher);
        if (eligible <= 0 || !voucher.canUse(eligible)) {
            voucherRejected.setValue(new Event<>(voucher));
            return;
        }
        checkout.selectVoucher(voucher);
        usedVoucher = voucher;
        pointUsed = false; // the backend applies either the points or a voucher
        recompute();
    }

    public Voucher usedVoucher() {
        return usedVoucher;
    }

    /**
     * Called on every change of the promo code field: checks the code with {@code GET buyer/promotions/:promo_code};
     * a valid one takes its {@code discount} off the shopping cost.
     */
    public void onPromoCode(final String code) {
        final int seq = ++promoSeq;
        promoCode = code == null ? "" : code.trim();
        promotion = null;
        promoCodeMessage = null;
        if (promoCode.isEmpty()) {
            promoCodeState = CheckoutSummary.PROMO_NONE;
            recompute();
            return;
        }
        if (!isPromoCodeFormat(promoCode)) {
            promoCodeState = CheckoutSummary.PROMO_INVALID;
            recompute();
            return;
        }
        promoCodeState = CheckoutSummary.PROMO_CHECKING;
        recompute();
        checkout.getBuyerPromotion(promoCode, res -> {
            if (seq != promoSeq) {
                return; // a newer code was typed meanwhile
            }
            if (res.isSuccess() && res.data != null) {
                promotion = res.data;
                promoCodeState = CheckoutSummary.PROMO_VALID;
            } else {
                promoCodeState = CheckoutSummary.PROMO_INVALID;
                promoCodeMessage = res.code == 404 ? null : res.message;
            }
            recompute();
        });
    }

    /** Codes are letters, digits and dashes (the backend's {@code PromotionCodeRegex}). */
    static boolean isPromoCodeFormat(String code) {
        return code != null && code.matches("[a-zA-Z0-9-]+");
    }

    /** The promotion's discount, at most what is left of the shopping cost (never negative). */
    static long promotionDeduction(@Nullable BuyerPromotion promotion, long shoppingLeft) {
        return promotion == null ? 0 : Math.max(0, Math.min(promotion.discount, shoppingLeft));
    }

    // ------------------------------------------------------------------ totals

    private void recompute() {
        if (init == null) {
            return;
        }
        CheckoutSummary s = new CheckoutSummary();
        s.isFormCompleted = name.trim().length() >= 1 && phone.trim().length() >= 1 && address.trim().length() >= 1;
        long shoppingTotal = init.shoppingTotal;
        long totalShippingFee = init.totalShippingFee;

        // the voucher: discount on the delivery cost (voucher_type 0) or the shopping cost
        long voucherValue = 0;
        statusVoucher = null;
        if (usedVoucher != null && !init.voucherEnabled) {
            checkout.clearUsedVoucher();
            usedVoucher = null;
        }
        int voucherExcludedItems = 0;
        if (usedVoucher != null) {
            // the items of the voucher's excluded products count toward neither its minimum nor its discount
            long eligible = eligibleShoppingCost(usedVoucher);
            boolean usable = eligible > 0 && usedVoucher.canUse(eligible);
            statusVoucher = usable ? "aktif" : "tidak berlaku";
            voucherValue = usable ? usedVoucher.deduction(eligible, totalShippingFee) : 0;
            voucherExcludedItems = usedVoucher.excludedItemCount(init.cartItems);
        }
        long shoppingVoucher = usedVoucher != null && usedVoucher.voucherType != Voucher.TYPE_DELIVERY_COST
                ? voucherValue : 0;
        long promoCodeDiscount = promotionDeduction(promotion, shoppingTotal - shoppingVoucher);
        long netSubTotal = shoppingTotal - shoppingVoucher - promoCodeDiscount;
        long pointOutValue = pointUsed ? init.point : 0;
        if (pointOutValue >= netSubTotal) {
            pointOutValue = netSubTotal;
        }
        // the wallet is always on: it pays what is left, up to the balance (no minimum total)
        long walletDiscount = walletDeduction(init.myWalletTotal, (shoppingTotal + totalShippingFee)
                - (voucherValue + pointOutValue + promoCodeDiscount));

        s.isPointUsed = pointUsed;
        s.voucherEnabled = init.voucherEnabled;
        s.goodsCount = init.goodsCount;
        s.subTotal = shoppingTotal;
        s.totalShippingFee = totalShippingFee;
        s.walletDiscount = walletDiscount;
        s.voucherDiscount = voucherValue;
        s.pointOutValue = pointOutValue;
        s.point = init.point;
        s.overallTotal = (shoppingTotal + totalShippingFee)
                - (voucherValue + walletDiscount + pointOutValue + promoCodeDiscount);
        s.shippingFeeExplanation = init.shippingFeeExplanation;
        s.usedVoucher = usedVoucher;
        s.statusVoucher = statusVoucher;
        s.voucherExcludedItems = voucherExcludedItems;
        s.promoCodeDiscount = promoCodeDiscount;
        s.promoCodeState = promoCodeState;
        s.promoCodeMessage = promoCodeMessage;
        summary.setValue(s);
    }

    // ------------------------------------------------------------------ order

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    /** The payment channels for the amount to pay (loaded again when the amount changes). */
    public LiveData<Resource<List<PaymentChannel>>> channels(long amount) {
        if (channels == null || channelsAmount != amount) {
            channels = payment.getPaymentChannels(amount);
            channelsAmount = amount;
        }
        return channels;
    }

    /**
     * Places the order ({@code POST buyer/transactions}) with the chosen channel's id as {@code payment_channel_id};
     * the answer arrives in {@link #orderResult()}.
     */
    public void placeOrder(final PaymentChannel channel) {
        ShippingSchedule j = schedule.getValue();
        if (init == null || j == null || Boolean.TRUE.equals(orderBusy.getValue())) {
            return;
        }
        PaymentRepository.Order o = new PaymentRepository.Order();
        o.cartId = init.cartId;
        o.cartItems = init.cartItems;
        o.recipientName = name;
        o.recipientMobilePhone = phone;
        o.buyerNote = note;
        o.deliveryAddressId = init.deliveryAddressId;
        o.deliveryDatetime = j.deliveryTime;
        o.pointsDiscounted = pointUsed;
        o.voucherId = usedVoucher != null && init.voucherEnabled ? usedVoucher.id : null;
        o.promotionId = promotion != null ? promotion.id : null;
        o.walletAmount = init.myWalletTotal;
        o.paymentChannelId = channel.id;
        orderBusy.setValue(true);
        payment.createTransaction(o, res -> {
            orderBusy.setValue(false);
            if (res.isSuccess() && res.data != null) {
                checkout.resetOrdered(); // the items left in the cart are checked again
            }
            orderResult.setValue(new Event<>(res.isSuccess() && res.data != null
                    ? new OrderOutcome(res.data, null)
                    : new OrderOutcome(null, res.message)));
        });
    }

    /** The wallet deduction: what is left to pay, up to the wallet balance (never negative). */
    static long walletDeduction(long walletBalance, long due) {
        return Math.max(0, Math.min(walletBalance, due));
    }
}
