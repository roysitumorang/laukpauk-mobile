package id.laukpauk.ui.orders;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.Collections;

import id.laukpauk.R;
import id.laukpauk.data.model.orders.BuyerTransaction;
import id.laukpauk.databinding.ViewPaymentPanelBinding;
import id.laukpauk.ui.common.Messages;

/**
 * How to pay a pending order, whichever payment gateway it went to: by {@code payment_type} a code to copy (a
 * virtual account or a store payment code), a QRIS code drawn from {@code payment_code}, or {@code payment_url} to
 * open; then the gateway's steps ({@code payment_instructions}) and the deadline.
 */
public final class PaymentPanel {
    private PaymentPanel() {}

    /** Fills {@code container} for {@code t}; empties and hides it when nothing is left to pay. */
    public static void bind(Fragment f, ViewGroup container, @Nullable BuyerTransaction t) {
        container.removeAllViews();
        boolean show = t != null && t.status == BuyerTransaction.STATUS_PENDING && t.paymentAmount > 0
                && (!TextUtils.isEmpty(t.paymentCode) || !TextUtils.isEmpty(t.paymentUrl));
        container.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) {
            return;
        }
        ViewPaymentPanelBinding b = ViewPaymentPanelBinding.inflate(LayoutInflater.from(f.requireContext()), container, true);
        int type = t.paymentType == null ? BuyerTransaction.PAYMENT_TYPE_CODE : t.paymentType;
        boolean code = type == BuyerTransaction.PAYMENT_TYPE_CODE && !TextUtils.isEmpty(t.paymentCode);
        boolean qr = type == BuyerTransaction.PAYMENT_TYPE_QR && !TextUtils.isEmpty(t.paymentCode);
        b.codeLabel.setText(qr ? R.string.payment_scan_qr : R.string.payment_code);
        b.codeLabel.setVisibility(code || qr ? View.VISIBLE : View.GONE);
        b.codeRow.setVisibility(code ? View.VISIBLE : View.GONE);
        if (code) {
            b.code.setText(t.paymentCode);
            b.copy.setOnClickListener(v -> copy(f, t.paymentCode));
        }
        Bitmap bitmap = qr ? qrCode(t.paymentCode, 600) : null;
        b.qr.setVisibility(bitmap != null ? View.VISIBLE : View.GONE);
        b.qr.setImageBitmap(bitmap);
        b.open.setVisibility(!TextUtils.isEmpty(t.paymentUrl) ? View.VISIBLE : View.GONE);
        b.open.setOnClickListener(v -> {
            if (!OrderUi.openUrl(f, t.paymentUrl)) {
                Messages.snack(f, f.getString(R.string.payment_open_failed));
            }
        });
        String due = OrderUi.format(t.paymentDueDate, "d MMMM yyyy HH:mm");
        b.due.setVisibility(due.isEmpty() ? View.GONE : View.VISIBLE);
        b.due.setText(f.getString(R.string.payment_due, due));
        String steps = instructions(t.paymentInstructions);
        b.instructions.setVisibility(steps.isEmpty() ? View.GONE : View.VISIBLE);
        b.instructions.setText(steps);
    }

    /** The steps, numbered, under their title. */
    static String instructions(@Nullable BuyerTransaction.PaymentInstructions i) {
        if (i == null || i.steps == null || i.steps.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        // plain Java (no TextUtils), so unit tests can run it
        if (i.title != null && !i.title.isEmpty()) {
            sb.append(i.title).append('\n');
        }
        for (int n = 0; n < i.steps.size(); n++) {
            sb.append(n + 1).append(". ").append(i.steps.get(n));
            if (n < i.steps.size() - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    /** A QR code of {@code content}, {@code size} pixels square; null when it can't be encoded. */
    @Nullable
    static Bitmap qrCode(String content, int size) {
        try {
            BitMatrix m = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size,
                    Collections.singletonMap(EncodeHintType.MARGIN, 1));
            int[] pixels = new int[size * size];
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    pixels[y * size + x] = m.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.RGB_565);
        } catch (WriterException | IllegalArgumentException e) {
            return null;
        }
    }

    private static void copy(Fragment f, String code) {
        ClipboardManager cm = (ClipboardManager) f.requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(f.getString(R.string.payment_code), code));
        }
        Messages.snack(f, f.getString(R.string.payment_copied));
    }
}
