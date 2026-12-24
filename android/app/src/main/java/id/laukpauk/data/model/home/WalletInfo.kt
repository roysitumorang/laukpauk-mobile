package id.laukpauk.data.model.home

/** Dompet / voucher / poin summary shown on the home page (signed-in users). */
class WalletInfo(
    @JvmField val walletTotal: Long,
    @JvmField val voucherCount: Int,
    @JvmField val points: Long,
)
