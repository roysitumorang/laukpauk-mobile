package id.laukpauk.util

import id.laukpauk.BuildConfig

/** The build's environment, ENVIRONMENT in laukpauk.properties: "development", "testing" or "production". */
object Environment {

    /** A development build: shows developer tools such as the payment simulation. */
    @JvmStatic
    fun isDevelopment(): Boolean = BuildConfig.ENVIRONMENT == "development"
}
