package id.laukpauk.data.model.gift;

import androidx.annotation.Nullable;

import java.util.List;

/** The backend envelopes of the gift endpoints. */
public final class GiftResponses {
    private GiftResponses() {
    }

    /** {@code GET buyer/gifts}: the gifts valid now in {@code data} ([] while gifts are off). */
    public static final class Gifts {
        @Nullable public List<Gift> data;
    }
}
