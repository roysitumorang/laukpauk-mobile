package id.laukpauk.ui.product;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StrikethroughSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.PopupMenu;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.R;
import id.laukpauk.data.model.product.BuyerProduct;
import id.laukpauk.data.model.product.BuyerProductVariant;
import id.laukpauk.data.model.product.UnitSheetData;
import id.laukpauk.databinding.ItemProductUnitOptionsBinding;
import id.laukpauk.databinding.SheetProductUnitBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.ui.common.AuthGate;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.util.Currency;

/**
 * The "Pilihan Satuan" bottom sheet: pick a variant (unit) of a product and a quantity, and add it to the cart
 * ({@code POST buyer/cart}). The variants with their prices come with the product of {@code GET buyer/products/:id}.
 */
final class ShowProductUnit {

    private final Fragment fragment;
    private final AppContainer c;
    private final BottomSheetDialog dialog;
    private final SheetProductUnitBinding b;
    private final List<Row> rows = new ArrayList<>();
    @Nullable private Row selected;
    private boolean adding;

    private static final class Row {
        BuyerProductVariant v;
        ItemProductUnitOptionsBinding b;
        int quantity = 1;
    }

    static void show(Fragment fragment, UnitSheetData data) {
        new ShowProductUnit(fragment, data);
    }

    private ShowProductUnit(Fragment fragment, UnitSheetData data) {
        this.fragment = fragment;
        this.c = AppContainer.from(fragment.requireContext());
        Context ctx = fragment.requireContext();
        dialog = new BottomSheetDialog(ctx);
        b = SheetProductUnitBinding.inflate(LayoutInflater.from(ctx));
        dialog.setContentView(b.getRoot());

        BuyerProduct p = data.product;
        if (p != null) {
            b.name.setText(p.name);
            b.category.setText(p.categoryName != null && !p.categoryName.trim().isEmpty() ? p.categoryName
                    : ctx.getString(R.string.product_category_unknown));
            Images.circle(b.photo, Images.product(p.photo));
        }
        b.buy.setOnClickListener(v -> onBuy());

        if (p == null || p.readyStock) {
            showRows(p == null ? null : p.variants);
        } else {
            b.outOfStock.setVisibility(View.VISIBLE);
        }
        dialog.show();
    }

    private void showRows(@Nullable List<BuyerProductVariant> variants) {
        LayoutInflater inflater = LayoutInflater.from(b.getRoot().getContext());
        if (variants != null) {
            for (BuyerProductVariant v : variants) {
                if (v == null || v.id == null) {
                    continue;
                }
                Row row = new Row();
                row.v = v;
                row.b = ItemProductUnitOptionsBinding.inflate(inflater, b.rows, false);
                bindRow(row);
                b.rows.addView(row.b.getRoot());
                rows.add(row);
            }
        }
        if (rows.isEmpty()) {
            Images.asset(b.emptyImage, "empty.png");
            b.emptyRows.setVisibility(View.VISIBLE);
        }
    }

    /** Unit, price (the selling price struck through when discounted), the discount, and a 1-10 quantity. */
    private void bindRow(Row row) {
        Context ctx = row.b.getRoot().getContext();
        BuyerProductVariant v = row.v;
        row.b.title.setText(v.stockUnit == null ? "" : v.stockUnit);
        SpannableStringBuilder sb = new SpannableStringBuilder(Currency.formatRupiah(v.price(), 0) + " ");
        if (v.hasDiscount() && v.price() < v.sellingPrice) {
            int start = sb.length();
            sb.append(" ").append(Currency.formatRupiah(v.sellingPrice, 0));
            sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(ctx, R.color.text_muted)), start, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new StrikethroughSpan(), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        row.b.subtitle.setText(sb);
        String discount = discountText(ctx, v);
        row.b.maxOrder.setVisibility(discount == null ? View.GONE : View.VISIBLE);
        row.b.maxOrder.setText(discount);
        row.b.quantityBox.setVisibility(View.VISIBLE);
        row.b.quantity.setText(String.valueOf(row.quantity));
        row.b.quantityBox.setOnClickListener(view -> {
            PopupMenu menu = new PopupMenu(ctx, row.b.quantityBox);
            for (int q = 1; q <= 10; q++) {
                menu.getMenu().add(0, q, q, String.valueOf(q));
            }
            menu.setOnMenuItemClickListener(item -> {
                row.quantity = item.getItemId();
                row.b.quantity.setText(String.valueOf(row.quantity));
                select(row);
                return true;
            });
            menu.show();
        });
        row.b.getRoot().setOnClickListener(view -> select(row));
    }

    /** "Diskon 10 %" / "Diskon Rp. 2.000", plus "untuk pembelian min. 3" when it starts from a quantity. */
    @Nullable
    private static String discountText(Context ctx, BuyerProductVariant v) {
        if (!v.hasDiscount()) {
            return null;
        }
        String text = v.discountType == BuyerProductVariant.DISCOUNT_PERCENTAGE
                ? ctx.getString(R.string.product_discount, String.valueOf(v.discountRate))
                : ctx.getString(R.string.product_discount_amount, Currency.formatRupiah(v.discountAmount, 0));
        if (v.discountMinimumQuantity > 1) {
            text = ctx.getString(R.string.product_discount_from_quantity, text, (int) v.discountMinimumQuantity);
        }
        return text;
    }

    private void select(Row row) {
        selected = row;
        for (Row r : rows) {
            r.b.radio.setChecked(r == row);
        }
        b.buy.setVisibility(View.VISIBLE);
    }

    /** Adds the chosen variant to the cart; a signed-out buyer is sent to Login first. */
    private void onBuy() {
        Row row = selected;
        if (row == null || adding) {
            return;
        }
        if (!AuthGate.isSignedIn(fragment)) {
            dialog.dismiss();
            NavHostFragment.findNavController(fragment).navigate(R.id.loginFragment);
            return;
        }
        adding = true;
        b.buy.setEnabled(false);
        c.cartRepository.addVariant(row.v.id, row.quantity, result -> {
            dialog.dismiss();
            if (!fragment.isAdded()) {
                return;
            }
            if (result.isSuccess()) {
                Messages.cartSnack(fragment, fragment.getString(R.string.product_cart_success));
            } else {
                String msg = fragment.getString(R.string.product_cart_failed);
                String reason = result.message == null ? "" : result.message.trim();
                Messages.info(fragment, fragment.getString(R.string.product_cart),
                        reason.isEmpty() ? msg : msg + "\n" + reason, null);
            }
        });
    }
}
