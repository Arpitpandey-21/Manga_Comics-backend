package manga.app.comics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class CreatorMangaBreakdownItem {

    private Long mangaId;
    private String mangaTitle;
    private Integer effectivePriceInr;
    @JsonProperty("isCustomPrice")
    private boolean isCustomPrice;
    private Integer freeChapterLimit;
    private long unlocksCount;
    private long earnedPaise;

    public CreatorMangaBreakdownItem() {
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

    public Integer getEffectivePriceInr() {
        return effectivePriceInr;
    }

    public void setEffectivePriceInr(Integer effectivePriceInr) {
        this.effectivePriceInr = effectivePriceInr;
    }

    @JsonProperty("isCustomPrice")
    public boolean isCustomPrice() {
        return isCustomPrice;
    }

    @JsonProperty("isCustomPrice")
    public void setCustomPrice(boolean customPrice) {
        isCustomPrice = customPrice;
    }

    public Integer getFreeChapterLimit() {
        return freeChapterLimit;
    }

    public void setFreeChapterLimit(Integer freeChapterLimit) {
        this.freeChapterLimit = freeChapterLimit;
    }

    public long getUnlocksCount() {
        return unlocksCount;
    }

    public void setUnlocksCount(long unlocksCount) {
        this.unlocksCount = unlocksCount;
    }

    public long getEarnedPaise() {
        return earnedPaise;
    }

    public void setEarnedPaise(long earnedPaise) {
        this.earnedPaise = earnedPaise;
    }
}
