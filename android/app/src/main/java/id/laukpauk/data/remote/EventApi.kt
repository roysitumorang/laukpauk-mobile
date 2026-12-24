package id.laukpauk.data.remote

import id.laukpauk.data.model.event.EventTicket
import retrofit2.Response
import retrofit2.http.POST

/** The buyer's event stream (`GET buyer/events`, opened by [eventStream]) needs a ticket first. */
interface EventApi {

    /** A single-use ticket for `GET buyer/events?ticket=`, valid for a minute. */
    @POST("buyer/events/ticket")
    suspend fun buyerTicket(): Response<EventTicket.Envelope>
}
