package manga.app.comics.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import manga.app.comics.dto.AdminCreatorPricingItemResponse;
import manga.app.comics.dto.AdminOverviewResponse;
import manga.app.comics.dto.CreatePayoutRequest;
import manga.app.comics.dto.CreatorMangaBreakdownItem;
import manga.app.comics.dto.CreatorMangaPricingResponse;
import manga.app.comics.dto.CreatorPayoutResponse;
import manga.app.comics.dto.CreatorRevenueResponse;
import manga.app.comics.dto.UpdateCreatorMangaPricingRequest;
import manga.app.comics.entity.AppPaymentConfigEntity;
import manga.app.comics.entity.CreatorPayoutRequestEntity;
import manga.app.comics.entity.MangaEntity;
import manga.app.comics.entity.PaymentRequestStatus;
import manga.app.comics.entity.PayoutStatus;
import manga.app.comics.entity.UserEntity;
import manga.app.comics.exception.LoginRequiredException;
import manga.app.comics.exception.PaymentApiException;
import manga.app.comics.repository.CreatorPayoutRequestRepository;
import manga.app.comics.repository.MangaRepository;
import manga.app.comics.repository.ManualPaymentRequestRepository;
import manga.app.comics.repository.UserMangaUnlockRepository;
import manga.app.comics.repository.UserRepository;

@Service
public class RevenueAndPayoutService {

    private final ManualPaymentService manualPaymentService;
    private final UserRepository userRepository;
    private final MangaRepository mangaRepository;
    private final UserMangaUnlockRepository unlockRepository;
    private final ManualPaymentRequestRepository paymentRequestRepository;
    private final CreatorPayoutRequestRepository payoutRepository;

    private record MangaUnlockAggregate(long count, long grossPaise, long creatorEarnedPaise) {
    }

    public RevenueAndPayoutService(
            ManualPaymentService manualPaymentService,
            UserRepository userRepository,
            MangaRepository mangaRepository,
            UserMangaUnlockRepository unlockRepository,
            ManualPaymentRequestRepository paymentRequestRepository,
            CreatorPayoutRequestRepository payoutRepository) {
        this.manualPaymentService = manualPaymentService;
        this.userRepository = userRepository;
        this.mangaRepository = mangaRepository;
        this.unlockRepository = unlockRepository;
        this.paymentRequestRepository = paymentRequestRepository;
        this.payoutRepository = payoutRepository;
    }

    @Transactional
    public CreatorMangaPricingResponse updateCreatorMangaPricing(
            Long mangaId,
            UpdateCreatorMangaPricingRequest request,
            Authentication authentication) {
        if (request == null) {
            throw new PaymentApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Request body is required");
        }

        MangaEntity manga = mangaRepository.findById(mangaId)
                .orElseThrow(() -> new PaymentApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Manga not found"));

        String currentEmail = authentication != null ? authentication.getName() : null;
        boolean isAdmin = hasRoleAdmin(authentication);
        if (!isAdmin && (currentEmail == null || !currentEmail.equalsIgnoreCase(manga.getCreatorUsername()))) {
            throw new PaymentApiException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "You are not allowed to update pricing for this series");
        }

        AppPaymentConfigEntity config = manualPaymentService.getOrCreateConfig();
        Integer customPrice = request.getCustomUnlockPriceInr();
        if (customPrice != null) {
            int minPrice = config.getMinMangaPriceInr();
            int maxPrice = config.getMaxMangaPriceInr();
            if (customPrice != 0 && (customPrice < minPrice || customPrice > maxPrice)) {
                throw new PaymentApiException(
                        HttpStatus.BAD_REQUEST,
                        "BAD_REQUEST",
                        "Custom unlock price must be 0 (free) or between ₹" + minPrice + " and ₹" + maxPrice);
            }
        }

        Integer customLimit = request.getCustomFreeChapterLimit();
        if (customLimit != null && customLimit < 0) {
            throw new PaymentApiException(
                    HttpStatus.BAD_REQUEST,
                    "BAD_REQUEST",
                    "customFreeChapterLimit must be 0 or greater");
        }

        manga.setCustomUnlockPriceInr(customPrice);
        manga.setCustomFreeChapterLimit(customLimit);
        MangaEntity saved = mangaRepository.save(manga);

        int effectivePrice = saved.getCustomUnlockPriceInr() != null
                ? saved.getCustomUnlockPriceInr()
                : config.getDefaultUnlockPriceInr();
        int effectiveLimit = saved.getCustomFreeChapterLimit() != null
                ? saved.getCustomFreeChapterLimit()
                : config.getDefaultFreeChapterLimit();

        CreatorMangaPricingResponse response = new CreatorMangaPricingResponse();
        response.setMangaId(saved.getId());
        response.setMangaTitle(saved.getTitle());
        response.setCustomUnlockPriceInr(saved.getCustomUnlockPriceInr());
        response.setCustomFreeChapterLimit(saved.getCustomFreeChapterLimit());
        response.setDefaultUnlockPriceInr(config.getDefaultUnlockPriceInr());
        response.setDefaultFreeChapterLimit(config.getDefaultFreeChapterLimit());
        response.setEffectivePriceInr(effectivePrice);
        response.setEffectiveFreeChapterLimit(effectiveLimit);
        response.setHasCustomPrice(saved.getCustomUnlockPriceInr() != null);
        return response;
    }

    public CreatorRevenueResponse getCreatorRevenue(Authentication authentication) {
        UserEntity creator = findAuthenticatedUser(authentication);
        AppPaymentConfigEntity config = manualPaymentService.getOrCreateConfig();

        long totalUnlocks = unlockRepository.countByCreatorUserId(creator.getId());
        long totalGrossPaise = unlockRepository.sumGrossPaiseByCreatorUserId(creator.getId());
        long totalEarnedPaise = unlockRepository.sumCreatorSharePaiseByCreatorUserId(creator.getId());
        long totalPaidOutPaise = payoutRepository.sumAmountPaiseByCreatorUserIdAndStatus(
                creator.getId(), PayoutStatus.PAID);
        long pendingPayoutPaise = payoutRepository.sumAmountPaiseByCreatorUserIdAndStatus(
                creator.getId(), PayoutStatus.PENDING);
        long availableBalancePaise = Math.max(0L, totalEarnedPaise - totalPaidOutPaise - pendingPayoutPaise);

        List<MangaEntity> creatorManga = mangaRepository.findByCreatorUsernameOrderByCreatedAtDesc(creator.getEmail());
        Map<Long, MangaUnlockAggregate> statsByMangaId = loadMangaStats(creatorManga);

        List<CreatorMangaBreakdownItem> breakdown = creatorManga.stream().map(m -> {
            MangaUnlockAggregate stats = statsByMangaId.getOrDefault(m.getId(), new MangaUnlockAggregate(0L, 0L, 0L));
            int effectivePrice = m.getCustomUnlockPriceInr() != null
                    ? m.getCustomUnlockPriceInr()
                    : config.getDefaultUnlockPriceInr();
            int freeLimit = m.getCustomFreeChapterLimit() != null
                    ? m.getCustomFreeChapterLimit()
                    : config.getDefaultFreeChapterLimit();

            CreatorMangaBreakdownItem item = new CreatorMangaBreakdownItem();
            item.setMangaId(m.getId());
            item.setMangaTitle(m.getTitle());
            item.setEffectivePriceInr(effectivePrice);
            item.setCustomPrice(m.getCustomUnlockPriceInr() != null);
            item.setFreeChapterLimit(freeLimit);
            item.setUnlocksCount(stats.count());
            item.setEarnedPaise(stats.creatorEarnedPaise());
            return item;
        }).toList();

        List<CreatorPayoutResponse> recentPayouts = payoutRepository
                .findByCreatorUserIdOrderByCreatedAtDesc(creator.getId())
                .stream()
                .map(this::toPayoutResponse)
                .toList();

        CreatorRevenueResponse response = new CreatorRevenueResponse();
        response.setCreatorRevenuePercent(config.getCreatorRevenuePercent());
        response.setMinPayoutInr(config.getMinPayoutInr());
        response.setPayoutUpiId(creator.getPayoutUpiId());
        response.setTotalUnlocks(totalUnlocks);
        response.setTotalGrossPaise(totalGrossPaise);
        response.setTotalEarnedPaise(totalEarnedPaise);
        response.setTotalPaidOutPaise(totalPaidOutPaise);
        response.setPendingPayoutPaise(pendingPayoutPaise);
        response.setAvailableBalancePaise(availableBalancePaise);
        response.setMangaBreakdown(breakdown);
        response.setRecentPayouts(recentPayouts);
        return response;
    }

    @Transactional
    public CreatorPayoutResponse requestCreatorPayout(CreatePayoutRequest request, Authentication authentication) {
        UserEntity creator = findAuthenticatedUser(authentication);
        AppPaymentConfigEntity config = manualPaymentService.getOrCreateConfig();

        String requestedUpi = request != null && request.getUpiId() != null ? request.getUpiId().trim() : null;
        String effectiveUpi;
        if (requestedUpi != null && !requestedUpi.isBlank()) {
            creator.setPayoutUpiId(requestedUpi);
            userRepository.save(creator);
            effectiveUpi = requestedUpi;
        } else if (creator.getPayoutUpiId() != null && !creator.getPayoutUpiId().isBlank()) {
            effectiveUpi = creator.getPayoutUpiId().trim();
        } else {
            throw new PaymentApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "UPI ID is required for payout");
        }

        if (payoutRepository.existsByCreatorUserIdAndStatus(creator.getId(), PayoutStatus.PENDING)) {
            throw new PaymentApiException(
                    HttpStatus.CONFLICT,
                    "CONFLICT",
                    "A payout request is already pending");
        }

        long totalEarnedPaise = unlockRepository.sumCreatorSharePaiseByCreatorUserId(creator.getId());
        long totalPaidOutPaise = payoutRepository.sumAmountPaiseByCreatorUserIdAndStatus(
                creator.getId(), PayoutStatus.PAID);
        long pendingPayoutPaise = payoutRepository.sumAmountPaiseByCreatorUserIdAndStatus(
                creator.getId(), PayoutStatus.PENDING);
        long availableBalancePaise = totalEarnedPaise - totalPaidOutPaise - pendingPayoutPaise;

        long minPayoutPaise = config.getMinPayoutInr() * 100L;
        if (availableBalancePaise < minPayoutPaise) {
            throw new PaymentApiException(
                    HttpStatus.BAD_REQUEST,
                    "BAD_REQUEST",
                    "Minimum payout amount is ₹" + config.getMinPayoutInr());
        }

        CreatorPayoutRequestEntity payout = new CreatorPayoutRequestEntity();
        payout.setCreatorUserId(creator.getId());
        payout.setCreatorEmail(creator.getEmail());
        payout.setAmountPaise(availableBalancePaise);
        payout.setUpiId(effectiveUpi);
        payout.setStatus(PayoutStatus.PENDING);

        CreatorPayoutRequestEntity saved = payoutRepository.save(payout);
        return toPayoutResponse(saved);
    }

    public AdminOverviewResponse getAdminDashboardOverview() {
        LocalDateTime now = LocalDateTime.now();

        long totalUsers = userRepository.count();
        long enabledUsers = userRepository.countByEnabledTrue();
        long totalCreators = userRepository.countByRoleIgnoreCase("ROLE_CREATOR");
        long totalManga = mangaRepository.count();
        long active24h = userRepository.countByLastActiveAtGreaterThanEqual(now.minusHours(24));
        long active7d = userRepository.countByLastActiveAtGreaterThanEqual(now.minusDays(7));

        long totalUnlocks = unlockRepository.count();
        long totalGrossPaise = unlockRepository.sumTotalGrossPaise();
        long totalPlatformPaise = unlockRepository.sumTotalPlatformSharePaise();
        long totalCreatorEarnedPaise = unlockRepository.sumTotalCreatorSharePaise();
        long totalCreatorPaidOutPaise = payoutRepository.sumAmountPaiseByStatus(PayoutStatus.PAID);
        long creatorLiabilityPaise = Math.max(0L, totalCreatorEarnedPaise - totalCreatorPaidOutPaise);

        long pendingPayments = paymentRequestRepository.countByStatus(PaymentRequestStatus.PENDING);
        long pendingPayouts = payoutRepository.countByStatus(PayoutStatus.PENDING);

        AdminOverviewResponse response = new AdminOverviewResponse();
        response.setTotalUsers(totalUsers);
        response.setEnabledUsers(enabledUsers);
        response.setTotalCreators(totalCreators);
        response.setTotalManga(totalManga);
        response.setActiveUsersLast24h(active24h);
        response.setActiveUsersLast7d(active7d);
        response.setTotalUnlocks(totalUnlocks);
        response.setTotalGrossRevenuePaise(totalGrossPaise);
        response.setTotalPlatformRevenuePaise(totalPlatformPaise);
        response.setTotalCreatorLiabilityPaise(creatorLiabilityPaise);
        response.setPendingPaymentRequestsCount(pendingPayments);
        response.setPendingCreatorPayoutsCount(pendingPayouts);
        return response;
    }

    public List<AdminCreatorPricingItemResponse> getAdminCreatorsPricing() {
        AppPaymentConfigEntity config = manualPaymentService.getOrCreateConfig();
        List<MangaEntity> allManga = mangaRepository.findAllByOrderByCreatedAtDesc();
        if (allManga.isEmpty()) {
            return List.of();
        }

        List<String> creatorEmails = allManga.stream()
                .map(MangaEntity::getCreatorUsername)
                .filter(Objects::nonNull)
                .map(String::trim)
                .distinct()
                .toList();

        Map<String, String> usernamesByEmail = new HashMap<>();
        if (!creatorEmails.isEmpty()) {
            userRepository.findByEmailIn(creatorEmails)
                    .forEach(u -> usernamesByEmail.put(u.getEmail().toLowerCase(Locale.ROOT), u.getUsername()));
        }

        Map<Long, MangaUnlockAggregate> statsByMangaId = loadMangaStats(allManga);

        return allManga.stream().map(m -> {
            MangaUnlockAggregate stats = statsByMangaId.getOrDefault(m.getId(), new MangaUnlockAggregate(0L, 0L, 0L));
            int effectivePrice = m.getCustomUnlockPriceInr() != null
                    ? m.getCustomUnlockPriceInr()
                    : config.getDefaultUnlockPriceInr();
            int freeLimit = m.getCustomFreeChapterLimit() != null
                    ? m.getCustomFreeChapterLimit()
                    : config.getDefaultFreeChapterLimit();
            String email = m.getCreatorUsername();
            String displayUsername = email != null
                    ? usernamesByEmail.getOrDefault(email.toLowerCase(Locale.ROOT), email)
                    : null;

            AdminCreatorPricingItemResponse item = new AdminCreatorPricingItemResponse();
            item.setMangaId(m.getId());
            item.setMangaTitle(m.getTitle());
            item.setCreatorEmail(email);
            item.setCreatorUsername(displayUsername);
            item.setDefaultPriceInr(config.getDefaultUnlockPriceInr());
            item.setCustomUnlockPriceInr(m.getCustomUnlockPriceInr());
            item.setEffectivePriceInr(effectivePrice);
            item.setHasCustomPrice(m.getCustomUnlockPriceInr() != null);
            item.setFreeChapterLimit(freeLimit);
            item.setTotalUnlocks(stats.count());
            item.setTotalGrossPaise(stats.grossPaise());
            item.setCreatorEarnedPaise(stats.creatorEarnedPaise());
            return item;
        }).toList();
    }

    public List<CreatorPayoutResponse> getAdminPayouts(String statusParam) {
        PayoutStatus status = parsePayoutStatus(statusParam);
        return payoutRepository.findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(this::toPayoutResponse)
                .toList();
    }

    @Transactional
    public CreatorPayoutResponse markPayoutPaid(Long payoutId, String payoutUtr, Authentication authentication) {
        CreatorPayoutRequestEntity payout = payoutRepository.findById(payoutId)
                .orElseThrow(() -> new PaymentApiException(
                        HttpStatus.NOT_FOUND, "NOT_FOUND", "Payout request not found"));

        if (payout.getStatus() != PayoutStatus.PENDING) {
            throw new PaymentApiException(
                    HttpStatus.CONFLICT,
                    "CONFLICT",
                    "Only pending payout requests can be marked paid");
        }

        payout.setStatus(PayoutStatus.PAID);
        payout.setPayoutUtr(payoutUtr != null && !payoutUtr.isBlank() ? payoutUtr.trim() : null);
        payout.setProcessedAt(LocalDateTime.now());
        payout.setProcessedByEmail(authentication.getName());
        return toPayoutResponse(payoutRepository.save(payout));
    }

    @Transactional
    public CreatorPayoutResponse rejectPayout(Long payoutId, String reason, Authentication authentication) {
        if (reason == null || reason.isBlank()) {
            throw new PaymentApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Rejection reason is required");
        }

        CreatorPayoutRequestEntity payout = payoutRepository.findById(payoutId)
                .orElseThrow(() -> new PaymentApiException(
                        HttpStatus.NOT_FOUND, "NOT_FOUND", "Payout request not found"));

        if (payout.getStatus() != PayoutStatus.PENDING) {
            throw new PaymentApiException(
                    HttpStatus.CONFLICT,
                    "CONFLICT",
                    "Only pending payout requests can be rejected");
        }

        payout.setStatus(PayoutStatus.REJECTED);
        payout.setRejectionReason(reason.trim());
        payout.setProcessedAt(LocalDateTime.now());
        payout.setProcessedByEmail(authentication.getName());
        return toPayoutResponse(payoutRepository.save(payout));
    }

    private Map<Long, MangaUnlockAggregate> loadMangaStats(List<MangaEntity> mangaList) {
        Map<Long, MangaUnlockAggregate> stats = new HashMap<>();
        if (mangaList.isEmpty()) {
            return stats;
        }
        List<Long> ids = mangaList.stream().map(MangaEntity::getId).toList();
        for (Object[] row : unlockRepository.aggregateStatsByMangaIds(ids)) {
            Long mangaId = (Long) row[0];
            long count = ((Number) row[1]).longValue();
            long gross = ((Number) row[2]).longValue();
            long earned = ((Number) row[3]).longValue();
            stats.put(mangaId, new MangaUnlockAggregate(count, gross, earned));
        }
        return stats;
    }

    private UserEntity findAuthenticatedUser(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new LoginRequiredException("Authentication required");
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new LoginRequiredException("Authenticated user account not found"));
    }

    private boolean hasRoleAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private PayoutStatus parsePayoutStatus(String statusParam) {
        if (statusParam == null || statusParam.isBlank()) {
            return PayoutStatus.PENDING;
        }
        try {
            return PayoutStatus.valueOf(statusParam.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new PaymentApiException(
                    HttpStatus.BAD_REQUEST,
                    "BAD_REQUEST",
                    "Invalid status. Allowed values: PENDING, PAID, REJECTED");
        }
    }

    private CreatorPayoutResponse toPayoutResponse(CreatorPayoutRequestEntity entity) {
        CreatorPayoutResponse dto = new CreatorPayoutResponse();
        dto.setPayoutId(entity.getId());
        dto.setCreatorUserId(entity.getCreatorUserId());
        dto.setCreatorEmail(entity.getCreatorEmail());
        dto.setAmountPaise(entity.getAmountPaise());
        dto.setUpiId(entity.getUpiId());
        dto.setStatus(entity.getStatus());
        dto.setPayoutUtr(entity.getPayoutUtr());
        dto.setRejectionReason(entity.getRejectionReason());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setProcessedAt(entity.getProcessedAt());
        dto.setProcessedByEmail(entity.getProcessedByEmail());
        return dto;
    }
}
