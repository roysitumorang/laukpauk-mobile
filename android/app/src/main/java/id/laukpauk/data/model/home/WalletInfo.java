package id.laukpauk.data.model.home;


/** Dompet / voucher / poin summary shown on the home page (signed-in users). */
public class WalletInfo {
    public final long walletTotal;
    public final int voucherCount;
    public final long points;

    public WalletInfo(long walletTotal, int voucherCount, long points) {
        this.walletTotal = walletTotal;
        this.voucherCount = voucherCount;
        this.points = points;
    }
}
