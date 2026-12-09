package id.laukpauk.ui.common;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import id.laukpauk.R;
import id.laukpauk.data.Resource;
import id.laukpauk.data.repository.CodeWait;
import id.laukpauk.data.repository.WhatsappCode;
import id.laukpauk.data.repository.BaseRepository.ResultCallback;
import id.laukpauk.databinding.ViewWhatsappCodeBinding;

/**
 * Shows a code for the user to send from the account's WhatsApp ({@code view_whatsapp_code}) and polls every
 * {@link #POLL_MILLIS} until it came, expired or the screen went. "Kirim lewat WhatsApp" opens WhatsApp with the
 * message already written. A poll that fails to connect is simply asked again.
 */
public final class WhatsappCodePanel {

    private static final long POLL_MILLIS = 2000;

    /** Asks the backend once where the code stands. */
    public interface Poll<T> {
        void poll(ResultCallback<CodeWait<T>> callback);
    }

    /** What became of the code. */
    public interface Listener<T> {
        void onDone(T value);

        /** expired, or replaced by a newer code: ask for a new one */
        void onExpired();

        /** refused for another reason, with the backend's message */
        void onRefused(String message);
    }

    private final Fragment fragment;
    private final ViewWhatsappCodeBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** bumped by every show and hide, so a poll answering for an older code is ignored */
    private int generation;

    public WhatsappCodePanel(@NonNull Fragment fragment, @NonNull ViewWhatsappCodeBinding binding) {
        this.fragment = fragment;
        this.binding = binding;
    }

    /** Shows otp and polls until it came (onDone), expired (onExpired) or was refused (onRefused). */
    public <T> void show(@NonNull WhatsappCode otp, @NonNull Poll<T> poll, @NonNull Listener<T> listener) {
        int shown = ++generation;
        handler.removeCallbacksAndMessages(null);
        String digits = otp.code.length() == 6 ? otp.code.substring(0, 3) + " " + otp.code.substring(3) : otp.code;
        binding.whatsappCodeDigits.setText(digits);
        binding.whatsappCodeStatus.setText(fragment.getString(R.string.whatsapp_code_waiting,
                new SimpleDateFormat("HH:mm", new Locale("id", "ID")).format(new Date(otp.expiresAtMillis))));
        binding.whatsappCodeSend.setOnClickListener(v -> {
            try {
                fragment.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(otp.whatsapp)));
            } catch (ActivityNotFoundException e) {
                Messages.snack(fragment, fragment.getString(R.string.whatsapp_code_no_app));
            }
        });
        binding.whatsappCodeRoot.setVisibility(View.VISIBLE);
        schedule(shown, otp, poll, listener, POLL_MILLIS);
    }

    /** Hides the code and stops polling; call it from onDestroyView too. */
    public void hide() {
        generation++;
        handler.removeCallbacksAndMessages(null);
        binding.whatsappCodeRoot.setVisibility(View.GONE);
    }

    public boolean isShown() {
        return binding.whatsappCodeRoot.getVisibility() == View.VISIBLE;
    }

    private <T> void schedule(int shown, WhatsappCode otp, Poll<T> poll, Listener<T> listener, long delay) {
        handler.postDelayed(() -> {
            if (shown != generation || !fragment.isAdded()) {
                return;
            }
            if (System.currentTimeMillis() >= otp.expiresAtMillis) {
                hide();
                listener.onExpired();
                return;
            }
            poll.poll(r -> answer(shown, otp, poll, listener, r));
        }, delay);
    }

    private <T> void answer(int shown, WhatsappCode otp, Poll<T> poll, Listener<T> listener, Resource<CodeWait<T>> r) {
        if (shown != generation || !fragment.isAdded()) {
            return;
        }
        if (!r.isSuccess() || r.data == null || r.data.state == CodeWait.State.WAITING) {
            schedule(shown, otp, poll, listener, POLL_MILLIS);
            return;
        }
        hide();
        switch (r.data.state) {
            case DONE:
                listener.onDone(r.data.value);
                break;
            case EXPIRED:
                listener.onExpired();
                break;
            default:
                listener.onRefused(r.data.message);
        }
    }
}
