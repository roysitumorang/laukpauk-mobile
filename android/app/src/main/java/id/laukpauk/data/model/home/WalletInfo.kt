package id.laukpauk.data.model.home

/** Dompet / voucher / poin summary shown on the home page (signed-in users). */
class WalletInfo(
    val walletTotal: Long,
    val voucherCount: Int,
    val points: Long,
)
