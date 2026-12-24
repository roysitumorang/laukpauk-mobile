package id.laukpauk.util

import android.net.Uri
import id.laukpauk.BuildConfig

/**
 * Values come from laukpauk.properties through BuildConfig - see laukpauk.properties.example.
 *
 * Image URLs come in full from the API.
 */
object ServerPath {

    const val apiBaseURL: String = BuildConfig.API_BASE_URL

    /** The backend's site, the scheme and host of [apiBaseURL] (`https://host`): its web pages. */
    @JvmStatic
    fun baseURL(): String {
        val api = Uri.parse(apiBaseURL)
        return "${api.scheme}://${api.encodedAuthority}"
    }
}
