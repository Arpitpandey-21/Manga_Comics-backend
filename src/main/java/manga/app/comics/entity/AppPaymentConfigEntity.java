package manga.app.comics.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_payment_config")
public class AppPaymentConfigEntity {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(nullable = false)
    private Integer defaultFreeChapterLimit = 15;

    @Column(nullable = false)
    private Integer defaultUnlockPriceInr = 15;

    @Column(nullable = false)
    private String upiId = "yourmerchant@okaxis";

    @Column(nullable = false)
    private String payeeName = "FlipLeaf";

    @Column(nullable = true)
    private Integer creatorRevenuePercent = 70;

    @Column(nullable = true)
    private Integer minPayoutInr = 100;

    @Column(nullable = true)
    private Integer minMangaPriceInr = 10;

    @Column(nullable = true)
    private Integer maxMangaPriceInr = 199;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public AppPaymentConfigEntity() {
    }

    @PrePersist
    protected void onCreate() {
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
