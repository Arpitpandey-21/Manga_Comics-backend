package manga.app.comics.entity;

import java.time.LocalDateTime;
import java.time.ZoneId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

@Entity
@Table(name = "manga_info")
public class MangaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false)
    private String author;
    @Column(nullable = true)
    private String description;
    @Column(nullable = false)
    private String creatorUsername;
    @Column(nullable = true, length = 1000)
    private String coverImageUrl;
    @Column(nullable = true, length = 1000)
    private String coverPath;
    @Enumerated(EnumType.STRING)
    private MangaStatus status;
    @Column(nullable = true)
    private Integer customFreeChapterLimit;
    @Column(nullable = true)
    private Integer customUnlockPriceInr;
     @Column(nullable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false)
    private LocalDateTime updatedAt;
    public MangaEntity()
    {

    }
    public MangaEntity(String title, String author, String description, String creatorUsername, String coverImageUrl, MangaStatus status) {
        this.title = title;
        this.author = author;
        this.description = description;
        this.creatorUsername = creatorUsername;
        this.coverImageUrl = coverImageUrl;
        this.status = status;
    }
    @PrePersist 
    protected void onCreate(){
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
    @PreUpdate 
    protected void onUpdate(){
        this.updatedAt = LocalDateTime.now();
    }
    public Long getId()
    {
        return id;
    }
    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }
    public String getAuthor() {
        return author;
    }
    public void setAuthor(String author) {
        this.author = author;
    }
    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }
    public String getCreatorUsername() {
        return creatorUsername;
    }
    public void setCreatorUsername(String creatorUsername) {
        this.creatorUsername = creatorUsername;
    }
    public String getCoverImageUrl() {
        return coverImageUrl;
    }
    public void setCoverImageUrl(String coverImageUrl) {
        this.coverImageUrl = coverImageUrl;
    }
    public String getCoverPath() {
        return coverPath;
    }
    public void setCoverPath(String coverPath) {
        this.coverPath = coverPath;
    }
    public MangaStatus getStatus() {
        return status;
    }
    public void setStatus(MangaStatus status) {
        this.status = status;
    }
    public Integer getCustomFreeChapterLimit() {
        return customFreeChapterLimit;
    }
    public void setCustomFreeChapterLimit(Integer customFreeChapterLimit) {
        this.customFreeChapterLimit = customFreeChapterLimit;
    }
    public Integer getCustomUnlockPriceInr() {
        return customUnlockPriceInr;
    }
    public void setCustomUnlockPriceInr(Integer customUnlockPriceInr) {
        this.customUnlockPriceInr = customUnlockPriceInr;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

}
