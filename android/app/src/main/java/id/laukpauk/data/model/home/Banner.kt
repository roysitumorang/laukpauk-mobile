package id.laukpauk.data.model.home

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * A hero slider banner, one entry of `data` in `GET buyer/banners`.
 * `photo` is the full image URL (`photo_url`); `name` and `description` may be empty.
 */
@JsonClass(generateAdapter = true)
class Banner {
    var id: String? = null
    var name: String? = null
    var description: String? = null
    @Json(name = "photo_url") var photo: String? = null
    var visible: Boolean? = null
}
