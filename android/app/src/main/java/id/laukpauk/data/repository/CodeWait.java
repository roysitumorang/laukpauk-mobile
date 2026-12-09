package id.laukpauk.data.repository;

import androidx.annotation.Nullable;

/** Where a poll for a code sent from the account's WhatsApp stands, with the flow's result once it came. */
public final class CodeWait<T> {
    public enum State {
        /** not received yet: poll again */
        WAITING,
        /** received: {@link #value} is the flow's result */
        DONE,
        /** expired or replaced by a newer code: ask for a new one */
        EXPIRED,
        /** refused for another reason, e.g. the account locked: {@link #message} is the backend's */
        REFUSED
    }

    public final State state;
    @Nullable
    public final T value;
    public final String message;

    private CodeWait(State state, @Nullable T value, String message) {
        this.state = state;
        this.value = value;
        this.message = message == null ? "" : message;
    }

    public static <T> CodeWait<T> waiting() {
        return new CodeWait<>(State.WAITING, null, "");
    }

    public static <T> CodeWait<T> done(@Nullable T value) {
        return new CodeWait<>(State.DONE, value, "");
    }

    public static <T> CodeWait<T> expired() {
        return new CodeWait<>(State.EXPIRED, null, "");
    }

    public static <T> CodeWait<T> refused(String message) {
        return new CodeWait<>(State.REFUSED, null, message);
    }
}
