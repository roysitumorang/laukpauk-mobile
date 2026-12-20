package id.laukpauk.data.remote;

import id.laukpauk.data.model.event.EventTicket;
import retrofit2.Call;
import retrofit2.http.POST;

/** The buyer's event stream ({@code GET buyer/events}, opened by {@link EventStream}) needs a ticket first. */
public interface EventApi {

    /** A single-use ticket for {@code GET buyer/events?ticket=}, valid for a minute. */
    @POST("buyer/events/ticket")
    Call<EventTicket.Envelope> buyerTicket();
}
