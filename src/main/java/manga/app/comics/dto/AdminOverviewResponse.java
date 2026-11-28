package manga.app.comics.dto;

public class AdminOverviewResponse {

    private long totalUsers;
    private long enabledUsers;
    private long totalCreators;
    private long totalManga;
    private long activeUsersLast24h;
    private long activeUsersLast7d;
    private long totalUnlocks;
    private long totalGrossRevenuePaise;
    private long totalPlatformRevenuePaise;
    private long totalCreatorLiabilityPaise;
    private long pendingPaymentRequestsCount;
    private long pendingCreatorPayoutsCount;

    public AdminOverviewResponse() {
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getEnabledUsers() {
        return enabledUsers;
    }

    public void setEnabledUsers(long enabledUsers) {
        this.enabledUsers = enabledUsers;
    }

    public long getTotalCreators() {
        return totalCreators;
    }

    public void setTotalCreators(long totalCreators) {
        this.totalCreators = totalCreators;
    }

    public long getTotalManga() {
        return totalManga;
    }

    public void setTotalManga(long totalManga) {
        this.totalManga = totalManga;
    }

    public long getActiveUsersLast24h() {
        return activeUsersLast24h;
    }

    public void setActiveUsersLast24h(long activeUsersLast24h) {
        this.activeUsersLast24h = activeUsersLast24h;
    }

    public long getActiveUsersLast7d() {
        return activeUsersLast7d;
    }

    public void setActiveUsersLast7d(long activeUsersLast7d) {
        this.activeUsersLast7d = activeUsersLast7d;
    }

    public long getTotalUnlocks() {
        return totalUnlocks;
    }

    public void setTotalUnlocks(long totalUnlocks) {
        this.totalUnlocks = totalUnlocks;
    }

    public long getTotalGrossRevenuePaise() {
        return totalGrossRevenuePaise;
    }

    public void setTotalGrossRevenuePaise(long totalGrossRevenuePaise) {
        this.totalGrossRevenuePaise = totalGrossRevenuePaise;
    }

    public long getTotalPlatformRevenuePaise() {
        return totalPlatformRevenuePaise;
    }

    public void setTotalPlatformRevenuePaise(long totalPlatformRevenuePaise) {
        this.totalPlatformRevenuePaise = totalPlatformRevenuePaise;
    }

    public long getTotalCreatorLiabilityPaise() {
        return totalCreatorLiabilityPaise;
    }

    public void setTotalCreatorLiabilityPaise(long totalCreatorLiabilityPaise) {
        this.totalCreatorLiabilityPaise = totalCreatorLiabilityPaise;
    }

    public long getPendingPaymentRequestsCount() {
        return pendingPaymentRequestsCount;
    }

    public void setPendingPaymentRequestsCount(long pendingPaymentRequestsCount) {
        this.pendingPaymentRequestsCount = pendingPaymentRequestsCount;
    }

    public long getPendingCreatorPayoutsCount() {
        return pendingCreatorPayoutsCount;
    }

    public void setPendingCreatorPayoutsCount(long pendingCreatorPayoutsCount) {
        this.pendingCreatorPayoutsCount = pendingCreatorPayoutsCount;
    }
}
