package manga.app.comics.dto;

public class CreatorMangaPricingResponse {

    private Long mangaId;
    private String mangaTitle;
    private Integer customUnlockPriceInr;
    private Integer customFreeChapterLimit;
    private Integer defaultUnlockPriceInr;
    private Integer defaultFreeChapterLimit;
    private Integer effectivePriceInr;
    private Integer effectiveFreeChapterLimit;
    private boolean hasCustomPrice;

    public CreatorMangaPricingResponse() {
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

    public Integer getCustomUnlockPriceInr() {
        return customUnlockPriceInr;
    }

    public void setCustomUnlockPriceInr(Integer customUnlockPriceInr) {
        this.customUnlockPriceInr = customUnlockPriceInr;
    }

    public Integer getCustomFreeChapterLimit() {
        return customFreeChapterLimit;
    }

    public void setCustomFreeChapterLimit(Integer customFreeChapterLimit) {
        this.customFreeChapterLimit = customFreeChapterLimit;
    }

    public Integer getDefaultUnlockPriceInr() {
        return defaultUnlockPriceInr;
    }

    public void setDefaultUnlockPriceInr(Integer defaultUnlockPriceInr) {
        this.defaultUnlockPriceInr = defaultUnlockPriceInr;
    }

    public Integer getDefaultFreeChapterLimit() {
        return defaultFreeChapterLimit;
    }

    public void setDefaultFreeChapterLimit(Integer defaultFreeChapterLimit) {
        this.defaultFreeChapterLimit = defaultFreeChapterLimit;
    }

    public Integer getEffectivePriceInr() {
        return effectivePriceInr;
    }

    public void setEffectivePriceInr(Integer effectivePriceInr) {
        this.effectivePriceInr = effectivePriceInr;
    }

    public Integer getEffectiveFreeChapterLimit() {
        return effectiveFreeChapterLimit;
    }

    public void setEffectiveFreeChapterLimit(Integer effectiveFreeChapterLimit) {
        this.effectiveFreeChapterLimit = effectiveFreeChapterLimit;
    }

    public boolean isHasCustomPrice() {
        return hasCustomPrice;
    }

    public void setHasCustomPrice(boolean hasCustomPrice) {
        this.hasCustomPrice = hasCustomPrice;
    }
}
