package id.laukpauk.util;

import id.laukpauk.BuildConfig;

/** Port of lib/libraries/Environment.dart. Value comes from ENVIRONMENT in laukpauk.properties. */
public final class Environment {
    private Environment() {}

    /** "development", "testing" or "production". */
    public static final String environment = BuildConfig.ENVIRONMENT;

    public static boolean isProduction() {
        return "production".equals(environment);
    }

    /** A development build: shows developer tools such as the payment simulation. */
    public static boolean isDevelopment() {
        return "development".equals(environment);
    }
}
