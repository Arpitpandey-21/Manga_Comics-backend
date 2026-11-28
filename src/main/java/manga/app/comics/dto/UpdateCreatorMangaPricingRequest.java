package manga.app.comics.dto;

public class UpdateCreatorMangaPricingRequest {

    private Integer customUnlockPriceInr;
    private Integer customFreeChapterLimit;

    public UpdateCreatorMangaPricingRequest() {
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
}
