package manga.app.comics.exception;

public class PaymentRequiredException extends RuntimeException {

    private final Long mangaId;
    private final Integer freeChapterLimit;
    private final Integer unlockPriceInr;
    private final String upiId;
    private final String payeeName;
    private final boolean pending;
    private final String pendingUtr;

    public PaymentRequiredException(
            Long mangaId,
            Integer freeChapterLimit,
            Integer unlockPriceInr,
            String upiId,
            String payeeName,
            boolean pending,
            String pendingUtr,
            String message) {
        super(message);
        this.mangaId = mangaId;
        this.freeChapterLimit = freeChapterLimit;
        this.unlockPriceInr = unlockPriceInr;
        this.upiId = upiId;
        this.payeeName = payeeName;
        this.pending = pending;
        this.pendingUtr = pendingUtr;
    }

    public Long getMangaId() {
        return mangaId;
    }

    public Integer getFreeChapterLimit() {
        return freeChapterLimit;
    }

    public Integer getUnlockPriceInr() {
        return unlockPriceInr;
    }

    public String getUpiId() {
        return upiId;
    }

    public String getPayeeName() {
        return payeeName;
    }

    public boolean isPending() {
        return pending;
    }

    public String getPendingUtr() {
        return pendingUtr;
    }
}
