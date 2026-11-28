package manga.app.comics.dto;

public class SubmitUtrRequest {

    private Long mangaId;
    private String utrNumber;

    public SubmitUtrRequest() {
    }

    public Long getMangaId() {
        return mangaId;
    }

    public void setMangaId(Long mangaId) {
        this.mangaId = mangaId;
    }

    public String getUtrNumber() {
        return utrNumber;
    }

    public void setUtrNumber(String utrNumber) {
        this.utrNumber = utrNumber;
    }
}
