package manga.app.comics.dto;

public class UpdatePaymentConfigRequest {

    private Integer defaultFreeChapterLimit;
    private Integer defaultUnlockPriceInr;
    private String upiId;
    private String payeeName;
    private Integer creatorRevenuePercent;
    private Integer minPayoutInr;
    private Integer minMangaPriceInr;
    private Integer maxMangaPriceInr;

    public UpdatePaymentConfigRequest() {
    }

    public Integer getDefaultFreeChapterLimit() {
        return defaultFreeChapterLimit;
    }

    public void setDefaultFreeChapterLimit(Integer defaultFreeChapterLimit) {
        this.defaultFreeChapterLimit = defaultFreeChapterLimit;
    }

    public Integer getDefaultUnlockPriceInr() {
        return defaultUnlockPriceInr;
    }

    public void setDefaultUnlockPriceInr(Integer defaultUnlockPriceInr) {
        this.defaultUnlockPriceInr = defaultUnlockPriceInr;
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

    public Integer getCreatorRevenuePercent() {
        return creatorRevenuePercent;
    }

    public void setCreatorRevenuePercent(Integer creatorRevenuePercent) {
        this.creatorRevenuePercent = creatorRevenuePercent;
    }

    public Integer getMinPayoutInr() {
        return minPayoutInr;
    }

    public void setMinPayoutInr(Integer minPayoutInr) {
        this.minPayoutInr = minPayoutInr;
    }

    public Integer getMinMangaPriceInr() {
        return minMangaPriceInr;
    }

    public void setMinMangaPriceInr(Integer minMangaPriceInr) {
        this.minMangaPriceInr = minMangaPriceInr;
    }

    public Integer getMaxMangaPriceInr() {
        return maxMangaPriceInr;
    }

    public void setMaxMangaPriceInr(Integer maxMangaPriceInr) {
        this.maxMangaPriceInr = maxMangaPriceInr;
    }
}
