package id.laukpauk.data.model.home

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * A hero slider banner, one entry of `data` in `GET buyer/banners`.
 * `photo` is the full image URL (`photo_url`); `name` and `description` may be empty.
 */
@JsonClass(generateAdapter = true)
class Banner {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    @JvmField var description: String? = null
    @Json(name = "photo_url") @JvmField var photo: String? = null
    @JvmField var visible: Boolean? = null
}
