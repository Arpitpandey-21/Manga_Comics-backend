package manga.app.comics.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import manga.app.comics.dto.MangaPaymentStatusResponse;
import manga.app.comics.dto.PaymentConfigResponse;
import manga.app.comics.dto.PaymentRequestResponse;
import manga.app.comics.dto.UpdatePaymentConfigRequest;
import manga.app.comics.entity.AppPaymentConfigEntity;
import manga.app.comics.entity.MangaEntity;
import manga.app.comics.entity.ManualPaymentRequestEntity;
import manga.app.comics.entity.PaymentRequestStatus;
import manga.app.comics.entity.UserEntity;
import manga.app.comics.entity.UserMangaUnlockEntity;
import manga.app.comics.exception.LoginRequiredException;
import manga.app.comics.exception.PaymentApiException;
import manga.app.comics.exception.PaymentRequiredException;
import manga.app.comics.repository.AppPaymentConfigRepository;
import manga.app.comics.repository.MangaRepository;
import manga.app.comics.repository.ManualPaymentRequestRepository;
import manga.app.comics.repository.UserMangaUnlockRepository;
import manga.app.comics.repository.UserRepository;

@Service
public class ManualPaymentService {

    private static final int FREE_PREVIEW_CHAPTER_LIMIT = 3;

    private final AppPaymentConfigRepository configRepository;
    private final ManualPaymentRequestRepository paymentRequestRepository;
    private final UserMangaUnlockRepository unlockRepository;
    private final MangaRepository mangaRepository;
    private final UserRepository userRepository;

    public ManualPaymentService(
            AppPaymentConfigRepository configRepository,
            ManualPaymentRequestRepository paymentRequestRepository,
            UserMangaUnlockRepository unlockRepository,
            MangaRepository mangaRepository,
            UserRepository userRepository) {
        this.configRepository = configRepository;
        this.paymentRequestRepository = paymentRequestRepository;
        this.unlockRepository = unlockRepository;
        this.mangaRepository = mangaRepository;
        this.userRepository = userRepository;
    }

    public MangaPaymentStatusResponse getMangaPaymentStatus(Long mangaId, Authentication authentication) {
        MangaEntity manga = mangaRepository.findById(mangaId)
                .orElseThrow(() -> new PaymentApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Manga not found"));

        AppPaymentConfigEntity config = getOrCreateConfig();
        int effectiveLimit = resolveFreeChapterLimit(manga, config);
        int effectivePrice = resolveUnlockPriceInr(manga, config);

        MangaPaymentStatusResponse response = new MangaPaymentStatusResponse();
        response.setMangaId(mangaId);
        response.setUnlocked(false);
        response.setPending(false);
        response.setPendingUtr(null);
        response.setLastRejectionReason(null);
        response.setFreeChapterLimit(effectiveLimit);
        response.setUnlockPriceInr(effectivePrice);
        response.setUpiId(config.getUpiId());
        response.setPayeeName(config.getPayeeName());

        if (!isAuthenticated(authentication)) {
            return response;
        }

        if (effectivePrice == 0) {
            response.setUnlocked(true);
            return response;
        }

        String userEmail = authentication.getName();
        if (hasRoleAdmin(authentication) || isCreator(manga, userEmail)) {
            response.setUnlocked(true);
            return response;
        }

        UserEntity user = findUserByEmail(userEmail);
        if (unlockRepository.existsByUserIdAndMangaId(user.getId(), mangaId)) {
            response.setUnlocked(true);
            return response;
        }

        Optional<ManualPaymentRequestEntity> pendingOpt = paymentRequestRepository
                .findFirstByUserIdAndMangaIdAndStatusOrderByCreatedAtDesc(
                        user.getId(), mangaId, PaymentRequestStatus.PENDING);
        if (pendingOpt.isPresent()) {
            response.setPending(true);
            response.setPendingUtr(pendingOpt.get().getUtrNumber());
            return response;
        }

        paymentRequestRepository.findFirstByUserIdAndMangaIdOrderByCreatedAtDesc(user.getId(), mangaId)
                .filter(req -> req.getStatus() == PaymentRequestStatus.REJECTED)
                .ifPresent(req -> response.setLastRejectionReason(req.getRejectionReason()));

        return response;
    }

    @Transactional
    public PaymentRequestResponse submitUtr(Long mangaId, String rawUtr, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            throw new LoginRequiredException("Please sign in to submit payment verification");
        }
        if (mangaId == null) {
            throw new PaymentApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "mangaId is required");
        }

        String optionalUtr = (rawUtr != null && !rawUtr.isBlank()) ? rawUtr.trim() : null;

        MangaEntity manga = mangaRepository.findById(mangaId)
                .orElseThrow(() -> new PaymentApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Manga not found"));

        UserEntity user = findUserByEmail(authentication.getName());
        AppPaymentConfigEntity config = getOrCreateConfig();
        int effectivePrice = resolveUnlockPriceInr(manga, config);

        if (effectivePrice == 0
                || hasRoleAdmin(authentication)
                || isCreator(manga, user.getEmail())
                || unlockRepository.existsByUserIdAndMangaId(user.getId(), mangaId)) {
            throw new PaymentApiException(HttpStatus.CONFLICT, "CONFLICT", "Series already unlocked");
        }

        if (paymentRequestRepository.existsByUserIdAndMangaIdAndStatus(
                user.getId(), mangaId, PaymentRequestStatus.PENDING)) {
            throw new PaymentApiException(
                    HttpStatus.CONFLICT,
                    "CONFLICT",
                    "Verification is already pending for this series");
        }

        ManualPaymentRequestEntity request = new ManualPaymentRequestEntity();
        request.setUserId(user.getId());
        request.setUsername(user.getUsername());
        request.setUserEmail(user.getEmail());
        request.setMangaId(mangaId);
        request.setAmountInr(effectivePrice);
        request.setUtrNumber(optionalUtr);
        request.setStatus(PaymentRequestStatus.PENDING);

        ManualPaymentRequestEntity saved = paymentRequestRepository.save(request);
        return toRequestResponse(saved, manga.getTitle());
    }

    public List<PaymentRequestResponse> getMyRequests(Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            throw new LoginRequiredException("Please sign in to view your payment requests");
        }
        UserEntity user = findUserByEmail(authentication.getName());
        List<ManualPaymentRequestEntity> requests = paymentRequestRepository
                .findByUserIdOrderByCreatedAtDesc(user.getId());
        return mapRequestsWithMangaTitles(requests);
    }

    public List<PaymentRequestResponse> getAdminRequests(String statusParam) {
        PaymentRequestStatus status = parseRequestStatus(statusParam);
        List<ManualPaymentRequestEntity> requests = paymentRequestRepository.findByStatusOrderByCreatedAtDesc(status);
        return mapRequestsWithMangaTitles(requests);
    }

    @Transactional
    public PaymentRequestResponse approveRequest(Long requestId, Authentication authentication) {
        ManualPaymentRequestEntity request = paymentRequestRepository.findById(requestId)
                .orElseThrow(() -> new PaymentApiException(
                        HttpStatus.NOT_FOUND, "NOT_FOUND", "Payment request not found"));

        if (request.getStatus() != PaymentRequestStatus.PENDING) {
            throw new PaymentApiException(
                    HttpStatus.CONFLICT,
                    "CONFLICT",
                    "Only pending payment requests can be approved");
        }

        MangaEntity manga = mangaRepository.findById(request.getMangaId())
                .orElseThrow(() -> new PaymentApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Manga not found"));

        request.setStatus(PaymentRequestStatus.APPROVED);
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedByEmail(authentication.getName());
        ManualPaymentRequestEntity savedRequest = paymentRequestRepository.save(request);

        if (!unlockRepository.existsByUserIdAndMangaId(request.getUserId(), request.getMangaId())) {
            AppPaymentConfigEntity config = getOrCreateConfig();
            int revenuePercent = config.getCreatorRevenuePercent() != null ? config.getCreatorRevenuePercent() : 70;
            long grossPaise = savedRequest.getAmountInr() * 100L;

            UserMangaUnlockEntity unlock = new UserMangaUnlockEntity();
            unlock.setUserId(request.getUserId());
            unlock.setMangaId(request.getMangaId());
            unlock.setPaymentRequestId(savedRequest.getId());
            unlock.setAmountPaidInr(savedRequest.getAmountInr());
            unlock.setGrossAmountPaise(grossPaise);

            Optional<UserEntity> creatorOpt = manga.getCreatorUsername() != null
                    ? userRepository.findByEmailIgnoreCase(manga.getCreatorUsername())
                    : Optional.empty();

            if (creatorOpt.isPresent() && !"ROLE_ADMIN".equalsIgnoreCase(creatorOpt.get().getRole())) {
                UserEntity creator = creatorOpt.get();
                long creatorSharePaise = Math.round(grossPaise * (revenuePercent / 100.0));
                unlock.setCreatorUserId(creator.getId());
                unlock.setCreatorEmail(creator.getEmail());
                unlock.setCreatorSharePaise(creatorSharePaise);
                unlock.setPlatformSharePaise(grossPaise - creatorSharePaise);
            } else {
                unlock.setCreatorUserId(null);
                unlock.setCreatorEmail(null);
                unlock.setCreatorSharePaise(0L);
                unlock.setPlatformSharePaise(grossPaise);
            }

            try {
                unlockRepository.save(unlock);
            } catch (DataIntegrityViolationException ignored) {
                // Already unlocked concurrently for this (userId, mangaId)
            }
        }

        return toRequestResponse(savedRequest, manga.getTitle());
    }

    @Transactional
    public PaymentRequestResponse rejectRequest(Long requestId, String reason, Authentication authentication) {
        if (reason == null || reason.isBlank()) {
            throw new PaymentApiException(
                    HttpStatus.BAD_REQUEST,
                    "BAD_REQUEST",
                    "Rejection reason is required");
        }

        ManualPaymentRequestEntity request = paymentRequestRepository.findById(requestId)
                .orElseThrow(() -> new PaymentApiException(
                        HttpStatus.NOT_FOUND, "NOT_FOUND", "Payment request not found"));

        if (request.getStatus() != PaymentRequestStatus.PENDING) {
            throw new PaymentApiException(
                    HttpStatus.CONFLICT,
                    "CONFLICT",
                    "Only pending payment requests can be rejected");
        }

        request.setStatus(PaymentRequestStatus.REJECTED);
        request.setRejectionReason(reason.trim());
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedByEmail(authentication.getName());
        ManualPaymentRequestEntity savedRequest = paymentRequestRepository.save(request);

        String mangaTitle = mangaRepository.findById(savedRequest.getMangaId())
                .map(MangaEntity::getTitle)
                .orElse(null);
        return toRequestResponse(savedRequest, mangaTitle);
    }

    public PaymentConfigResponse getConfig() {
        return toConfigResponse(getOrCreateConfig());
    }

    @Transactional
    public PaymentConfigResponse updateConfig(UpdatePaymentConfigRequest updateRequest) {
        if (updateRequest == null) {
            throw new PaymentApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Request body is required");
        }

        AppPaymentConfigEntity config = getOrCreateConfig();

        if (updateRequest.getDefaultFreeChapterLimit() != null) {
            if (updateRequest.getDefaultFreeChapterLimit() < 0) {
                throw new PaymentApiException(
                        HttpStatus.BAD_REQUEST,
                        "BAD_REQUEST",
                        "defaultFreeChapterLimit must be 0 or greater");
            }
            config.setDefaultFreeChapterLimit(updateRequest.getDefaultFreeChapterLimit());
        }

        if (updateRequest.getDefaultUnlockPriceInr() != null) {
            if (updateRequest.getDefaultUnlockPriceInr() < 1) {
                throw new PaymentApiException(
                        HttpStatus.BAD_REQUEST,
                        "BAD_REQUEST",
                        "defaultUnlockPriceInr must be at least 1");
            }
            config.setDefaultUnlockPriceInr(updateRequest.getDefaultUnlockPriceInr());
        }

        if (updateRequest.getUpiId() != null) {
            if (updateRequest.getUpiId().isBlank()) {
                throw new PaymentApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "upiId cannot be blank");
            }
            config.setUpiId(updateRequest.getUpiId().trim());
        }

        if (updateRequest.getPayeeName() != null) {
            if (updateRequest.getPayeeName().isBlank()) {
                throw new PaymentApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "payeeName cannot be blank");
            }
            config.setPayeeName(updateRequest.getPayeeName().trim());
        }

        if (updateRequest.getCreatorRevenuePercent() != null) {
            int pct = updateRequest.getCreatorRevenuePercent();
            if (pct < 0 || pct > 100) {
                throw new PaymentApiException(
                        HttpStatus.BAD_REQUEST,
                        "BAD_REQUEST",
                        "creatorRevenuePercent must be between 0 and 100");
            }
            config.setCreatorRevenuePercent(pct);
        }

        if (updateRequest.getMinPayoutInr() != null) {
            if (updateRequest.getMinPayoutInr() < 1) {
                throw new PaymentApiException(
                        HttpStatus.BAD_REQUEST,
                        "BAD_REQUEST",
                        "minPayoutInr must be at least 1");
            }
            config.setMinPayoutInr(updateRequest.getMinPayoutInr());
        }

        if (updateRequest.getMinMangaPriceInr() != null) {
            if (updateRequest.getMinMangaPriceInr() < 1) {
                throw new PaymentApiException(
                        HttpStatus.BAD_REQUEST,
                        "BAD_REQUEST",
                        "minMangaPriceInr must be at least 1");
            }
            config.setMinMangaPriceInr(updateRequest.getMinMangaPriceInr());
        }

        if (updateRequest.getMaxMangaPriceInr() != null) {
            if (updateRequest.getMaxMangaPriceInr() < 1) {
                throw new PaymentApiException(
                        HttpStatus.BAD_REQUEST,
                        "BAD_REQUEST",
                        "maxMangaPriceInr must be at least 1");
            }
            config.setMaxMangaPriceInr(updateRequest.getMaxMangaPriceInr());
        }

        if (config.getMinMangaPriceInr() > config.getMaxMangaPriceInr()) {
            throw new PaymentApiException(
                    HttpStatus.BAD_REQUEST,
                    "BAD_REQUEST",
                    "minMangaPriceInr cannot exceed maxMangaPriceInr");
        }

        AppPaymentConfigEntity saved = configRepository.save(config);
        return toConfigResponse(saved);
    }

    public void verifyChapterAccess(MangaEntity manga, Integer chapterNumber, Authentication authentication) {
        AppPaymentConfigEntity config = getOrCreateConfig();
        int effectiveLimit = resolveFreeChapterLimit(manga, config);

        if (chapterNumber <= effectiveLimit) {
            if (chapterNumber > FREE_PREVIEW_CHAPTER_LIMIT && !isAuthenticated(authentication)) {
                throw new LoginRequiredException("Please sign in to read Chapter 4 and beyond");
            }
            return;
        }

        if (!isAuthenticated(authentication)) {
            throw new LoginRequiredException("Please sign in to continue reading");
        }

        int effectivePrice = resolveUnlockPriceInr(manga, config);
        if (effectivePrice == 0) {
            return;
        }

        String userEmail = authentication.getName();
        if (hasRoleAdmin(authentication) || isCreator(manga, userEmail)) {
            return;
        }

        UserEntity user = findUserByEmail(userEmail);
        if (unlockRepository.existsByUserIdAndMangaId(user.getId(), manga.getId())) {
            return;
        }

        Optional<ManualPaymentRequestEntity> pendingOpt = paymentRequestRepository
                .findFirstByUserIdAndMangaIdAndStatusOrderByCreatedAtDesc(
                        user.getId(), manga.getId(), PaymentRequestStatus.PENDING);

        throw new PaymentRequiredException(
                manga.getId(),
                effectiveLimit,
                effectivePrice,
                config.getUpiId(),
                config.getPayeeName(),
                pendingOpt.isPresent(),
                pendingOpt.map(ManualPaymentRequestEntity::getUtrNumber).orElse(null),
                "Unlock Chapter " + (effectiveLimit + 1) + " and all future chapters for ₹" + effectivePrice);
    }

    public AppPaymentConfigEntity getOrCreateConfig() {
        AppPaymentConfigEntity config = configRepository.findById(AppPaymentConfigEntity.SINGLETON_ID)
                .orElseGet(() -> {
                    AppPaymentConfigEntity created = new AppPaymentConfigEntity();
                    created.setId(AppPaymentConfigEntity.SINGLETON_ID);
                    created.setDefaultFreeChapterLimit(15);
                    created.setDefaultUnlockPriceInr(15);
                    created.setUpiId("yourmerchant@okaxis");
                    created.setPayeeName("FlipLeaf");
                    created.setCreatorRevenuePercent(70);
                    created.setMinPayoutInr(100);
                    created.setMinMangaPriceInr(10);
                    created.setMaxMangaPriceInr(199);
                    return configRepository.save(created);
                });

        boolean patched = false;
        if (config.getCreatorRevenuePercent() == null) {
            config.setCreatorRevenuePercent(70);
            patched = true;
        }
        if (config.getMinPayoutInr() == null) {
            config.setMinPayoutInr(100);
            patched = true;
        }
        if (config.getMinMangaPriceInr() == null) {
            config.setMinMangaPriceInr(10);
            patched = true;
        }
        if (config.getMaxMangaPriceInr() == null) {
            config.setMaxMangaPriceInr(199);
            patched = true;
        }
        return patched ? configRepository.save(config) : config;
    }

    private int resolveFreeChapterLimit(MangaEntity manga, AppPaymentConfigEntity config) {
        return manga.getCustomFreeChapterLimit() != null
                ? manga.getCustomFreeChapterLimit()
                : config.getDefaultFreeChapterLimit();
    }

    private int resolveUnlockPriceInr(MangaEntity manga, AppPaymentConfigEntity config) {
        return manga.getCustomUnlockPriceInr() != null
                ? manga.getCustomUnlockPriceInr()
                : config.getDefaultUnlockPriceInr();
    }

    private UserEntity findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new LoginRequiredException("Authenticated user account not found"));
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getName() != null
                && !authentication.getName().isBlank();
    }

    private boolean hasRoleAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private boolean isCreator(MangaEntity manga, String userEmail) {
        return manga.getCreatorUsername() != null
                && userEmail != null
                && manga.getCreatorUsername().equalsIgnoreCase(userEmail);
    }

    private PaymentRequestStatus parseRequestStatus(String statusParam) {
        if (statusParam == null || statusParam.isBlank()) {
            return PaymentRequestStatus.PENDING;
        }
        try {
            return PaymentRequestStatus.valueOf(statusParam.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new PaymentApiException(
                    HttpStatus.BAD_REQUEST,
                    "BAD_REQUEST",
                    "Invalid status. Allowed values: PENDING, APPROVED, REJECTED");
        }
    }

    private List<PaymentRequestResponse> mapRequestsWithMangaTitles(List<ManualPaymentRequestEntity> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }
        List<Long> mangaIds = requests.stream().map(ManualPaymentRequestEntity::getMangaId).distinct().toList();
        Map<Long, String> titlesById = new HashMap<>();
        mangaRepository.findAllById(mangaIds).forEach(m -> titlesById.put(m.getId(), m.getTitle()));

        return requests.stream()
                .map(req -> toRequestResponse(req, titlesById.get(req.getMangaId())))
                .toList();
    }

    private PaymentRequestResponse toRequestResponse(ManualPaymentRequestEntity entity, String mangaTitle) {
        PaymentRequestResponse dto = new PaymentRequestResponse();
        dto.setRequestId(entity.getId());
        dto.setUserId(entity.getUserId());
        dto.setUsername(entity.getUsername());
        dto.setUserEmail(entity.getUserEmail());
        dto.setMangaId(entity.getMangaId());
        dto.setMangaTitle(mangaTitle);
        dto.setAmountInr(entity.getAmountInr());
        dto.setUtrNumber(entity.getUtrNumber());
        dto.setStatus(entity.getStatus());
        dto.setRejectionReason(entity.getRejectionReason());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setReviewedAt(entity.getReviewedAt());
        dto.setReviewedByEmail(entity.getReviewedByEmail());
        return dto;
    }

    private PaymentConfigResponse toConfigResponse(AppPaymentConfigEntity config) {
        PaymentConfigResponse dto = new PaymentConfigResponse();
        dto.setDefaultFreeChapterLimit(config.getDefaultFreeChapterLimit());
        dto.setDefaultUnlockPriceInr(config.getDefaultUnlockPriceInr());
        dto.setUpiId(config.getUpiId());
        dto.setPayeeName(config.getPayeeName());
        dto.setCreatorRevenuePercent(config.getCreatorRevenuePercent());
        dto.setMinPayoutInr(config.getMinPayoutInr());
        dto.setMinMangaPriceInr(config.getMinMangaPriceInr());
        dto.setMaxMangaPriceInr(config.getMaxMangaPriceInr());
        dto.setUpdatedAt(config.getUpdatedAt());
        return dto;
    }
}
