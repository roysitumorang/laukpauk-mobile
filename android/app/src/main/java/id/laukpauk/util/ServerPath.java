package id.laukpauk.util;

import id.laukpauk.BuildConfig;

/**
 * Port of lib/libraries/ServerPath.dart (which is git-ignored in the Flutter repo).
 * Values come from laukpauk.properties through BuildConfig - see laukpauk.properties.example.
 *
 * Image URLs come in full from the API.
 */
public final class ServerPath {
    private ServerPath() {}

    public static final String apiBaseURL = BuildConfig.API_BASE_URL;
    public static final String baseURL = BuildConfig.BASE_URL;

}
