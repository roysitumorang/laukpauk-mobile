package id.laukpauk.data.model.setting

import com.squareup.moshi.JsonClass

/** Envelopes of the `buyer/setting` endpoint (the payload is in `data`). */
object SettingResponses {
    /** `GET buyer/setting`. */
    @JsonClass(generateAdapter = true)
    class Buyer {
        @JvmField var data: BuyerSetting? = null
    }
}
