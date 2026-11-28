package manga.app.comics.dto;

public class AdminCreatorPricingItemResponse {

    private Long mangaId;
    private String mangaTitle;
    private String creatorEmail;
    private String creatorUsername;
    private Integer defaultPriceInr;
    private Integer customUnlockPriceInr;
    private Integer effectivePriceInr;
    private boolean hasCustomPrice;
    private Integer freeChapterLimit;
    private long totalUnlocks;
    private long totalGrossPaise;
    private long creatorEarnedPaise;

    public AdminCreatorPricingItemResponse() {
    }

    public Long getMangaId() {
        return mangaId;
    }

    public void setMangaId(Long mangaId) {
        this.mangaId = mangaId;
    }

    public String getMangaTitle() {
        return mangaTitle;
    }

    public void setMangaTitle(String mangaTitle) {
        this.mangaTitle = mangaTitle;
    }

    public String getCreatorEmail() {
        return creatorEmail;
    }

    public void setCreatorEmail(String creatorEmail) {
        this.creatorEmail = creatorEmail;
    }

    public String getCreatorUsername() {
        return creatorUsername;
    }

    public void setCreatorUsername(String creatorUsername) {
        this.creatorUsername = creatorUsername;
    }

    public Integer getDefaultPriceInr() {
        return defaultPriceInr;
    }

    public void setDefaultPriceInr(Integer defaultPriceInr) {
        this.defaultPriceInr = defaultPriceInr;
    }

    public Integer getCustomUnlockPriceInr() {
        return customUnlockPriceInr;
    }

    public void setCustomUnlockPriceInr(Integer customUnlockPriceInr) {
        this.customUnlockPriceInr = customUnlockPriceInr;
    }

    public Integer getEffectivePriceInr() {
        return effectivePriceInr;
    }

    public void setEffectivePriceInr(Integer effectivePriceInr) {
        this.effectivePriceInr = effectivePriceInr;
    }

    public boolean isHasCustomPrice() {
        return hasCustomPrice;
    }

    public void setHasCustomPrice(boolean hasCustomPrice) {
        this.hasCustomPrice = hasCustomPrice;
    }

    public Integer getFreeChapterLimit() {
        return freeChapterLimit;
    }

    public void setFreeChapterLimit(Integer freeChapterLimit) {
        this.freeChapterLimit = freeChapterLimit;
    }

    public long getTotalUnlocks() {
        return totalUnlocks;
    }

    public void setTotalUnlocks(long totalUnlocks) {
        this.totalUnlocks = totalUnlocks;
    }

    public long getTotalGrossPaise() {
        return totalGrossPaise;
    }

    public void setTotalGrossPaise(long totalGrossPaise) {
        this.totalGrossPaise = totalGrossPaise;
    }

    public long getCreatorEarnedPaise() {
        return creatorEarnedPaise;
    }

    public void setCreatorEarnedPaise(long creatorEarnedPaise) {
        this.creatorEarnedPaise = creatorEarnedPaise;
    }
}
