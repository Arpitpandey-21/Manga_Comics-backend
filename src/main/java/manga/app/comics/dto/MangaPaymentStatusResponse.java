package manga.app.comics.dto;

public class MangaPaymentStatusResponse {

    private Long mangaId;
    private boolean unlocked;
    private boolean pending;
    private String pendingUtr;
    private String lastRejectionReason;
    private Integer freeChapterLimit;
    private Integer unlockPriceInr;
    private String upiId;
    private String payeeName;

    public MangaPaymentStatusResponse() {
    }

    public Long getMangaId() {
        return mangaId;
    }

    public void setMangaId(Long mangaId) {
        this.mangaId = mangaId;
    }

    public boolean isUnlocked() {
        return unlocked;
    }

    public void setUnlocked(boolean unlocked) {
        this.unlocked = unlocked;
    }

    public boolean isPending() {
        return pending;
    }

    public void setPending(boolean pending) {
        this.pending = pending;
    }

    public String getPendingUtr() {
        return pendingUtr;
    }

    public void setPendingUtr(String pendingUtr) {
        this.pendingUtr = pendingUtr;
    }

    public String getLastRejectionReason() {
        return lastRejectionReason;
    }

    public void setLastRejectionReason(String lastRejectionReason) {
        this.lastRejectionReason = lastRejectionReason;
    }

    public Integer getFreeChapterLimit() {
        return freeChapterLimit;
    }

    public void setFreeChapterLimit(Integer freeChapterLimit) {
        this.freeChapterLimit = freeChapterLimit;
    }

    public Integer getUnlockPriceInr() {
        return unlockPriceInr;
    }

    public void setUnlockPriceInr(Integer unlockPriceInr) {
        this.unlockPriceInr = unlockPriceInr;
    }

    public String getUpiId() {
        return upiId;
    }

    public void setUpiId(String upiId) {
        this.upiId = upiId;
    }

    public String getPayeeName() {
        return payeeName;
    }

    public void setPayeeName(String payeeName) {
        this.payeeName = payeeName;
    }
}
