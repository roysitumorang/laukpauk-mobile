package id.laukpauk.data.model.voucher

import com.squareup.moshi.JsonClass

/** Response wrappers of the voucher endpoints. */
object VoucherResponses {
    /** `GET buyer/vouchers`: the backend envelope; the vouchers are in `data`. */
    @JsonClass(generateAdapter = true)
    class BuyerVouchers {
        @JvmField var data: List<Voucher?>? = null
    }

    /** `GET buyer/vouchers/:id`: the voucher is in `data`. */
    @JsonClass(generateAdapter = true)
    class BuyerVoucher {
        @JvmField var data: Voucher? = null
    }
}
