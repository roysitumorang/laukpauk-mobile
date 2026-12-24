package id.laukpauk.data.remote

/** [json] as the app's Moshi reads it. */
internal inline fun <reified T : Any> parseJson(json: String): T =
    ApiClient.createMoshi().adapter(T::class.java).fromJson(json)!!
