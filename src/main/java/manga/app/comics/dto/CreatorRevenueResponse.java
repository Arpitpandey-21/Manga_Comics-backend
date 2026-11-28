package manga.app.comics.dto;

import java.util.List;

public class CreatorRevenueResponse {

    private Integer creatorRevenuePercent;
    private Integer minPayoutInr;
    private String payoutUpiId;
    private long totalUnlocks;
    private long totalGrossPaise;
    private long totalEarnedPaise;
    private long totalPaidOutPaise;
    private long pendingPayoutPaise;
    private long availableBalancePaise;
    private List<CreatorMangaBreakdownItem> mangaBreakdown;
    private List<CreatorPayoutResponse> recentPayouts;

    public CreatorRevenueResponse() {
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

    public String getPayoutUpiId() {
        return payoutUpiId;
    }

    public void setPayoutUpiId(String payoutUpiId) {
        this.payoutUpiId = payoutUpiId;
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

    public long getTotalEarnedPaise() {
        return totalEarnedPaise;
    }

    public void setTotalEarnedPaise(long totalEarnedPaise) {
        this.totalEarnedPaise = totalEarnedPaise;
    }

    public long getTotalPaidOutPaise() {
        return totalPaidOutPaise;
    }

    public void setTotalPaidOutPaise(long totalPaidOutPaise) {
        this.totalPaidOutPaise = totalPaidOutPaise;
    }

    public long getPendingPayoutPaise() {
        return pendingPayoutPaise;
    }

    public void setPendingPayoutPaise(long pendingPayoutPaise) {
        this.pendingPayoutPaise = pendingPayoutPaise;
    }

    public long getAvailableBalancePaise() {
        return availableBalancePaise;
    }

    public void setAvailableBalancePaise(long availableBalancePaise) {
        this.availableBalancePaise = availableBalancePaise;
    }

    public List<CreatorMangaBreakdownItem> getMangaBreakdown() {
        return mangaBreakdown;
    }

    public void setMangaBreakdown(List<CreatorMangaBreakdownItem> mangaBreakdown) {
        this.mangaBreakdown = mangaBreakdown;
    }

    public List<CreatorPayoutResponse> getRecentPayouts() {
        return recentPayouts;
    }

    public void setRecentPayouts(List<CreatorPayoutResponse> recentPayouts) {
        this.recentPayouts = recentPayouts;
    }
}
