package id.laukpauk.data.remote;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import id.laukpauk.util.ServerPath;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.sse.EventSource;
import okhttp3.sse.EventSourceListener;
import okhttp3.sse.EventSources;

/**
 * An event stream (server-sent events) from the backend: its events are handed to the listener on the main thread.
 * Events only say that something changed; the screen then asks its usual endpoint, and keeps asking now and then as
 * a fallback, so a stream that fails or is missing (an older backend: 404) only makes the screen ask more often.
 */
public final class EventStream {

    /** What a stream says, on the main thread. */
    public interface Listener {
        void onEvent(@NonNull String name, @NonNull String data);

        /** the stream is open ({@code true}) or failed or ended ({@code false}) */
        default void onLive(boolean live) {
        }
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final EventSource source;
    private volatile boolean closed;

    private EventStream(@NonNull OkHttpClient client, @NonNull String path, @NonNull Listener listener) {
        // like the Retrofit APIs: path is relative to API_BASE_URL, which already holds the version (.../v1)
        String base = ServerPath.apiBaseURL.endsWith("/") ? ServerPath.apiBaseURL : ServerPath.apiBaseURL + "/";
        Request request = new Request.Builder()
                .url(base + path)
                .header("Accept", "text/event-stream")
                .build();
        source = EventSources.createFactory(client).newEventSource(request, new EventSourceListener() {
            @Override
            public void onOpen(@NonNull EventSource eventSource, @NonNull Response response) {
                post(() -> listener.onLive(true));
            }

            @Override
            public void onEvent(@NonNull EventSource eventSource, @Nullable String id, @Nullable String type,
                                @NonNull String data) {
                String name = type == null ? "message" : type;
                post(() -> listener.onEvent(name, data));
            }

            @Override
            public void onClosed(@NonNull EventSource eventSource) {
                post(() -> listener.onLive(false));
            }

            @Override
            public void onFailure(@NonNull EventSource eventSource, @Nullable Throwable t, @Nullable Response response) {
                post(() -> listener.onLive(false));
            }
        });
    }

    /** Opens the stream at path, relative to the API's base like the Retrofit APIs (e.g. {@code events/codes/...}). */
    @NonNull
    public static EventStream open(@NonNull OkHttpClient client, @NonNull String path, @NonNull Listener listener) {
        return new EventStream(client, path, listener);
    }

    /** Closes the stream; nothing more reaches the listener. */
    public void close() {
        closed = true;
        main.removeCallbacksAndMessages(null);
        source.cancel();
    }

    private void post(Runnable action) {
        main.post(() -> {
            if (!closed) {
                action.run();
            }
        });
    }
}
