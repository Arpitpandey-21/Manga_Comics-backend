package manga.app.comics.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "user_manga_unlocks",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = { "user_id", "manga_id" })
        }
)
public class UserMangaUnlockEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "manga_id", nullable = false)
    private Long mangaId;

    @Column(nullable = true)
    private Long paymentRequestId;

    @Column(nullable = false)
    private Integer amountPaidInr;

    @Column(nullable = true)
    private Long creatorUserId;

    @Column(nullable = true)
    private String creatorEmail;

    @Column(nullable = false, columnDefinition = "bigint default 0")
    private Long grossAmountPaise = 0L;

    @Column(nullable = false, columnDefinition = "bigint default 0")
    private Long creatorSharePaise = 0L;

    @Column(nullable = false, columnDefinition = "bigint default 0")
    private Long platformSharePaise = 0L;

    @Column(nullable = false, updatable = false)
    private LocalDateTime unlockedAt;

    public UserMangaUnlockEntity() {
    }

    @PrePersist
    protected void onCreate() {
        this.unlockedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getMangaId() {
        return mangaId;
    }

    public void setMangaId(Long mangaId) {
        this.mangaId = mangaId;
    }

    public Long getPaymentRequestId() {
        return paymentRequestId;
    }

    public void setPaymentRequestId(Long paymentRequestId) {
        this.paymentRequestId = paymentRequestId;
    }

    public Integer getAmountPaidInr() {
        return amountPaidInr;
    }

    public void setAmountPaidInr(Integer amountPaidInr) {
        this.amountPaidInr = amountPaidInr;
    }

    public Long getCreatorUserId() {
        return creatorUserId;
    }

    public void setCreatorUserId(Long creatorUserId) {
        this.creatorUserId = creatorUserId;
    }

    public String getCreatorEmail() {
        return creatorEmail;
    }

    public void setCreatorEmail(String creatorEmail) {
        this.creatorEmail = creatorEmail;
    }

    public Long getGrossAmountPaise() {
        return grossAmountPaise;
    }

    public void setGrossAmountPaise(Long grossAmountPaise) {
        this.grossAmountPaise = grossAmountPaise;
    }

    public Long getCreatorSharePaise() {
        return creatorSharePaise;
    }

    public void setCreatorSharePaise(Long creatorSharePaise) {
        this.creatorSharePaise = creatorSharePaise;
    }

    public Long getPlatformSharePaise() {
        return platformSharePaise;
    }

    public void setPlatformSharePaise(Long platformSharePaise) {
        this.platformSharePaise = platformSharePaise;
    }

    public LocalDateTime getUnlockedAt() {
        return unlockedAt;
    }

    public void setUnlockedAt(LocalDateTime unlockedAt) {
        this.unlockedAt = unlockedAt;
    }
}
