package id.laukpauk.data.model.address

import com.squareup.moshi.JsonClass

/** Envelopes of the `buyer/delivery_addresses` endpoints (the payload is in `data`). */
object AddressResponses {
    /** `GET buyer/delivery_addresses`: a page of addresses. */
    @JsonClass(generateAdapter = true)
    class AddressList {
        var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        var links: Links? = null
        var rows: List<BuyerAddress?>? = null
    }

    @JsonClass(generateAdapter = true)
    class Links {
        /** Full URL of the next page; empty on the last page. */
        var next: String? = null
    }

    /** `POST buyer/delivery_addresses` and `PUT buyer/delivery_addresses/:id`: the saved address. */
    @JsonClass(generateAdapter = true)
    class Saved {
        var data: BuyerAddress? = null
    }
}
