package manga.app.comics.dto;

import java.time.LocalDateTime;

import lombok.Getter;

@Getter
public class ChapterResponse {
    private Long id;
    private Long mangaId;
    private Integer chapterNumber;
    private String title;
    private LocalDateTime createdAt;
    private String pdfUrl;

    public ChapterResponse(Long id, Long mangaId, Integer chapterNumber, String title, LocalDateTime createdAt) {
        this(id, mangaId, chapterNumber, title, createdAt, null);
    }

    public ChapterResponse(
            Long id,
            Long mangaId,
            Integer chapterNumber,
            String title,
            LocalDateTime createdAt,
            String pdfUrl) {
        this.id = id;
        this.mangaId = mangaId;
        this.chapterNumber = chapterNumber;
        this.title = title;
        this.createdAt = createdAt;
        this.pdfUrl = pdfUrl;
    }
}
