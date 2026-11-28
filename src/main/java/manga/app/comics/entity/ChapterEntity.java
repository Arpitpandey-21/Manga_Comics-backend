package manga.app.comics.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity // Maps this class to the "chapters" table.
@Table(name = "chapters")
public class ChapterEntity {
    @Id // Primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Generates an auto-incremented ID.
    private Long id;
    @Column(nullable = false)
    private Integer chapterNumber;
    @Column(nullable = false)
    private String title;
    // Stores the Cloudinary PDF URL (or legacy path).
    @Column(nullable = false, length = 1000)
    private String pdfPath;
    // Each chapter belongs to one manga.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manga_id", nullable = false)
    private MangaEntity manga;
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    // Required by JPA.
    public ChapterEntity() {
    }
    // Sets the creation time before the entity is first inserted.
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
    public Long getId() {
        return id;
    }
    public Integer getChapterNumber() {
        return chapterNumber;
    }
    public void setChapterNumber(Integer chapterNumber) {
        this.chapterNumber = chapterNumber;
    }
    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }
    public String getPdfPath() {
        return pdfPath;
    }
    public void setPdfPath(String pdfPath) {
        this.pdfPath = pdfPath;
    }
    public MangaEntity getManga() {
        return manga;
    }
    public void setManga(MangaEntity manga) {
        this.manga = manga;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}