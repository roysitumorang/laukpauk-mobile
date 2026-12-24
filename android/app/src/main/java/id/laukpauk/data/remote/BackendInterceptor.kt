package id.laukpauk.data.remote

import java.util.UUID
import okhttp3.Interceptor
import okhttp3.Response

/** Adds the headers of [ApiClient] to the backend's requests, and reports a refused session. */
internal class BackendInterceptor(
    private val apiHost: String?,
    private val versionCode: String,
    private val session: Session,
    private val onSessionExpired: () -> Unit,
) : Interceptor {

    /** The stored session ([id.laukpauk.data.local.SessionStore]). */
    interface Session {
        /** The JWT; "" when signed out. */
        fun token(): String

        /** Forgets the session [sentToken] was refused for; true when there was one to forget. */
        fun expire(sentToken: String): Boolean
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.host != apiHost) {
            return chain.proceed(request)
        }
        val builder = request.newBuilder()
            .header("X-Version-Code", versionCode)
            .header("X-Request-Id", UUID.randomUUID().toString())
        // JSON, unless the request asks for something else (an event stream)
        if (request.header("Accept") == null) {
            builder.header("Accept", "application/json")
        }
        val ownAuthorization = request.header("Authorization") != null
        val token = session.token()
        var sent = ""
        if (token.isNotEmpty() && !ownAuthorization) {
            builder.header("Authorization", "Bearer $token")
            sent = token
        }
        val response = chain.proceed(builder.build())
        if (response.code == 401 && !ownAuthorization && session.expire(sent)) {
            onSessionExpired()
        }
        return response
    }
}
