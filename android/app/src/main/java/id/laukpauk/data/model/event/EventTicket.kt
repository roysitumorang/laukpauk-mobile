package id.laukpauk.data.model.event

import com.squareup.moshi.JsonClass

/** `POST buyer/events/ticket`: a ticket that opens one `GET buyer/events` within a minute. */
@JsonClass(generateAdapter = true)
class EventTicket {
    @JvmField var ticket: String? = null

    /** The response envelope. */
    @JsonClass(generateAdapter = true)
    class Envelope {
        @JvmField var data: EventTicket? = null
    }
}
