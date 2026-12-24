package id.laukpauk.data.model.push;

import androidx.annotation.Nullable;

/** Responses of {@link id.laukpauk.data.remote.PushApi}. */
public final class PushResponses {
    private PushResponses() {}

    public static final class NotificationTargetEnvelope {
        @Nullable public NotificationTarget data;
    }

    public static final class NotificationTarget {
        @Nullable public String id;
        @Nullable public String fid;
    }
}
