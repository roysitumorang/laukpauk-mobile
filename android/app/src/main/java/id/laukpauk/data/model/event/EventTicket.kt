package id.laukpauk.data.model.event

import com.squareup.moshi.JsonClass

/** `POST buyer/events/ticket`: a ticket that opens one `GET buyer/events` within a minute. */
@JsonClass(generateAdapter = true)
class EventTicket {
    var ticket: String? = null

    /** The response envelope. */
    @JsonClass(generateAdapter = true)
    class Envelope {
        var data: EventTicket? = null
    }
}
