package id.laukpauk.data.model.account

import com.squareup.moshi.JsonClass

/** Response envelopes of the account endpoints. */
object AccountResponses {
    /** `GET buyer/users/me`: the backend envelope; the user is in `data`. */
    @JsonClass(generateAdapter = true)
    class Me {
        var data: UserDetail? = null
    }
}
