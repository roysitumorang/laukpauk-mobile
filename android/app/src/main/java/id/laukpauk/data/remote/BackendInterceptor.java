package id.laukpauk.data.remote;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.util.UUID;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Adds the headers of {@link ApiClient} to the backend's requests, and reports a refused session. */
final class BackendInterceptor implements Interceptor {

    /** The stored session ({@link id.laukpauk.data.local.SessionStore}). */
    interface Session {
        /** The JWT; "" when signed out. */
        @Nullable
        String token();

        /** Forgets the session {@code sentToken} was refused for; true when there was one to forget. */
        boolean expire(String sentToken);
    }

    static final String HEADER_VERSION_CODE = "X-Version-Code";
    static final String HEADER_REQUEST_ID = "X-Request-Id";
    static final String HEADER_AUTHORIZATION = "Authorization";
    private static final String HEADER_ACCEPT = "Accept";
    private static final String JSON = "application/json";

    @Nullable private final String apiHost;
    private final String versionCode;
    private final Session session;
    private final Runnable onSessionExpired;

    BackendInterceptor(@Nullable String apiHost, String versionCode, Session session, Runnable onSessionExpired) {
        this.apiHost = apiHost;
        this.versionCode = versionCode;
        this.session = session;
        this.onSessionExpired = onSessionExpired;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        if (apiHost == null || !apiHost.equals(request.url().host())) {
            return chain.proceed(request);
        }
        Request.Builder builder = request.newBuilder()
                .header(HEADER_VERSION_CODE, versionCode)
                .header(HEADER_REQUEST_ID, UUID.randomUUID().toString());
        // JSON, unless the request asks for something else (an event stream)
        if (request.header(HEADER_ACCEPT) == null) {
            builder.header(HEADER_ACCEPT, JSON);
        }
        final boolean ownAuthorization = request.header(HEADER_AUTHORIZATION) != null;
        String token = session.token();
        String sent = "";
        if (token != null && !token.isEmpty() && !ownAuthorization) {
            builder.header(HEADER_AUTHORIZATION, "Bearer " + token);
            sent = token;
        }
        Response response = chain.proceed(builder.build());
        if (response.code() == 401 && !ownAuthorization && session.expire(sent)) {
            onSessionExpired.run();
        }
        return response;
    }
}
