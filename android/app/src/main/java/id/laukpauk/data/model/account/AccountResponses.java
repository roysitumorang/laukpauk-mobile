package id.laukpauk.data.model.account;

import com.squareup.moshi.Json;

import java.util.List;

/** Response envelopes of the account endpoints. */
public final class AccountResponses {
    private AccountResponses() {}

    /** {@code GET buyer/users/me}: the backend envelope; the user is in {@code data}. */
    public static class Me {
        @androidx.annotation.Nullable public UserDetail data;
    }

    public static class WalletRecordList {
        @Json(name = "riwayatDompet")
        public List<WalletRecords> walletRecords;
    }

    public static class PointRecordList {
        @Json(name = "riwayatPoint")
        public List<PointRecords> pointRecords;
    }

    public static class UpdateProfile {
        @Json(name = "statusUpdateProfil")
        public boolean updateProfileStatus;
    }

    public static class UpdatePhoto {
        @Json(name = "saveFotoProfil")
        public boolean saveProfilePhoto;
    }
}
