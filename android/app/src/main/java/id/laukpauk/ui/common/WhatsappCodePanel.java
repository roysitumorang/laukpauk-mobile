package id.laukpauk.ui.common;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import id.laukpauk.R;
import id.laukpauk.data.remote.EventStream;
import id.laukpauk.di.AppContainer;
import id.laukpauk.data.Resource;
import id.laukpauk.data.repository.CodeWait;
import id.laukpauk.data.repository.WhatsappCode;
import id.laukpauk.data.repository.BaseRepository.ResultCallback;
import id.laukpauk.databinding.ViewWhatsappCodeBinding;

/**
 * Shows a code for the user to send from the account's WhatsApp or Telegram, as the code's channel says
 * ({@code view_whatsapp_code}), and polls every {@link #POLL_MILLIS} until it came, expired or the screen went.
 * The code's event stream ({@code GET /v1/events/codes/:challenge}) says at once when it came, which polls right
 * away; while the stream is open the polls are only every {@link #STREAM_POLL_MILLIS}, in case an event is lost.
 * "Kirim lewat WhatsApp" opens WhatsApp with the message already written; "Kirim lewat Telegram" opens the store's
 * bot started with the code; that copies the code too, to paste when Telegram drops it from the link. A poll that
 * fails to connect is simply asked again. The code usually comes while the user is still in WhatsApp or Telegram,
 * where the screen can't navigate (Navigation ignores it once the state is saved): what became of it is told once
 * the screen is visible again.
 */
public final class WhatsappCodePanel {

    private static final long POLL_MILLIS = 2000;
    private static final long STREAM_POLL_MILLIS = 15000;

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
    /** the text above the code, with the app's name as %1$s */
    @StringRes
    private int note = R.string.whatsapp_code_note;
    /** the shown code's event stream, while it is open */
    private EventStream events;
    private boolean live;

    public WhatsappCodePanel(@NonNull Fragment fragment, @NonNull ViewWhatsappCodeBinding binding) {
        this.fragment = fragment;
        this.binding = binding;
    }

    /** Replaces the text above the code; note takes the app's name as %1$s. */
    public void setNote(@StringRes int note) {
        this.note = note;
    }

    /** Shows otp and polls until it came (onDone), expired (onExpired) or was refused (onRefused). */
    public <T> void show(@NonNull WhatsappCode otp, @NonNull Poll<T> poll, @NonNull Listener<T> listener) {
        int shown = ++generation;
        handler.removeCallbacksAndMessages(null);
        String digits = otp.code.length() == 6 ? otp.code.substring(0, 3) + " " + otp.code.substring(3) : otp.code;
        String app = fragment.getString(otp.isTelegram() ? R.string.messaging_app_telegram : R.string.messaging_app_whatsapp);
        binding.whatsappCodeNote.setText(fragment.getString(note, app));
        binding.whatsappCodeDigits.setText(digits);
        binding.whatsappCodeSend.setText(fragment.getString(R.string.whatsapp_code_send, app));
        binding.whatsappCodeStatus.setText(fragment.getString(R.string.whatsapp_code_waiting, app,
                new SimpleDateFormat("HH:mm", new Locale("id", "ID")).format(new Date(otp.expiresAtMillis))));
        binding.whatsappCodeSend.setOnClickListener(v -> {
            if (otp.isTelegram()) {
                ClipboardManager clipboard = (ClipboardManager) fragment.requireContext()
                        .getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText(app, otp.code));
                    Toast.makeText(fragment.requireContext(), R.string.whatsapp_code_copied, Toast.LENGTH_LONG).show();
                }
            }
            try {
                fragment.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(otp.link)));
            } catch (ActivityNotFoundException e) {
                Messages.snack(fragment, fragment.getString(R.string.whatsapp_code_no_app, app));
            }
        });
        binding.whatsappCodeRoot.setVisibility(View.VISIBLE);
        listen(shown, otp, poll, listener);
        schedule(shown, otp, poll, listener, POLL_MILLIS);
    }

    /** Hides the code and stops polling; call it from onDestroyView too. */
    public void hide() {
        generation++;
        handler.removeCallbacksAndMessages(null);
        closeEvents();
        binding.whatsappCodeRoot.setVisibility(View.GONE);
    }

    /** Opens the code's event stream: a state other than "waiting" polls at once. */
    private <T> void listen(int shown, WhatsappCode otp, Poll<T> poll, Listener<T> listener) {
        closeEvents();
        events = EventStream.open(AppContainer.from(fragment.requireContext()).apiClient.okHttp(),
                "/v1/events/codes/" + Uri.encode(otp.challenge), new EventStream.Listener() {
                    @Override
                    public void onEvent(@NonNull String name, @NonNull String data) {
                        if (shown != generation || !"code".equals(name)) {
                            return;
                        }
                        live = true;
                        String state;
                        try {
                            state = new JSONObject(data).optString("state", "waiting");
                        } catch (JSONException e) {
                            state = "waiting";
                        }
                        if ("waiting".equals(state)) {
                            return;
                        }
                        closeEvents();
                        handler.removeCallbacksAndMessages(null);
                        schedule(shown, otp, poll, listener, 0);
                    }

                    @Override
                    public void onLive(boolean open) {
                        if (shown == generation) {
                            live = open;
                        }
                    }
                });
    }

    private void closeEvents() {
        if (events != null) {
            events.close();
            events = null;
        }
        live = false;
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
                whenVisible(listener::onExpired);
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
            // not past the code's expiry, which is told at once
            long untilExpiry = Math.max(0, otp.expiresAtMillis - System.currentTimeMillis());
            schedule(shown, otp, poll, listener, Math.min(live ? STREAM_POLL_MILLIS : POLL_MILLIS, untilExpiry));
            return;
        }
        hide();
        CodeWait<T> result = r.data;
        whenVisible(() -> {
            switch (result.state) {
                case DONE:
                    listener.onDone(result.value);
                    break;
                case EXPIRED:
                    listener.onExpired();
                    break;
                default:
                    listener.onRefused(result.message);
            }
        });
    }

    /**
     * Runs action now when the screen is started, otherwise once it starts again (the user back from WhatsApp or
     * Telegram); dropped when the screen goes first.
     */
    private void whenVisible(Runnable action) {
        if (!fragment.isAdded() || fragment.getView() == null) {
            return;
        }
        Lifecycle lifecycle = fragment.getViewLifecycleOwner().getLifecycle();
        if (lifecycle.getCurrentState().isAtLeast(Lifecycle.State.STARTED)) {
            action.run();
            return;
        }
        lifecycle.addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStart(@NonNull LifecycleOwner owner) {
                lifecycle.removeObserver(this);
                if (fragment.isAdded()) {
                    action.run();
                }
            }

            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                lifecycle.removeObserver(this);
            }
        });
    }
}
