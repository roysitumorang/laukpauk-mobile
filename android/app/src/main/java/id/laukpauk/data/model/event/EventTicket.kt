package id.laukpauk.data.model.event;

import androidx.annotation.Nullable;

/** {@code POST buyer/events/ticket}: a ticket that opens one {@code GET buyer/events} within a minute. */
public final class EventTicket {

    @Nullable public String ticket;

    /** The response envelope. */
    public static final class Envelope {
        @Nullable public EventTicket data;
    }
}
