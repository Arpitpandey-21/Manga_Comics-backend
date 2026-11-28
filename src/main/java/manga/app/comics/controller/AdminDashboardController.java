package manga.app.comics.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import manga.app.comics.dto.AdminCreatorPricingItemResponse;
import manga.app.comics.dto.AdminOverviewResponse;
import manga.app.comics.dto.CreatorPayoutResponse;
import manga.app.comics.dto.MarkPayoutPaidRequest;
import manga.app.comics.dto.RejectPaymentRequest;
import manga.app.comics.service.RevenueAndPayoutService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {
    private final RevenueAndPayoutService revenueAndPayoutService;
    public AdminDashboardController(RevenueAndPayoutService revenueAndPayoutService) {
        this.revenueAndPayoutService = revenueAndPayoutService;
    }
    @GetMapping("/dashboard/overview")
    public ResponseEntity<AdminOverviewResponse> getOverview() {
        return ResponseEntity.ok(revenueAndPayoutService.getAdminDashboardOverview());
    }
    @GetMapping("/creators/pricing")
    public ResponseEntity<List<AdminCreatorPricingItemResponse>> getCreatorsPricing() {
        return ResponseEntity.ok(revenueAndPayoutService.getAdminCreatorsPricing());
    }
    @GetMapping("/payouts")
    public ResponseEntity<List<CreatorPayoutResponse>> getPayouts(
            @RequestParam(value = "status", defaultValue = "PENDING") String status) {
        return ResponseEntity.ok(revenueAndPayoutService.getAdminPayouts(status));
    }
    @PostMapping("/payouts/{payoutId}/mark-paid")
    public ResponseEntity<CreatorPayoutResponse> markPayoutPaid(
            @PathVariable Long payoutId,
            @RequestBody(required = false) MarkPayoutPaidRequest body,
            Authentication authentication) {
        String payoutUtrOrNote = null;
        if (body != null) {
            if (body.getPayoutUtr() != null && !body.getPayoutUtr().isBlank()) {
                payoutUtrOrNote = body.getPayoutUtr();
            } else if (body.getNote() != null && !body.getNote().isBlank()) {
                payoutUtrOrNote = body.getNote();
            }
        }
        return ResponseEntity.ok(revenueAndPayoutService.markPayoutPaid(payoutId, payoutUtrOrNote, authentication));
    }
    @PostMapping("/payouts/{payoutId}/reject")
    public ResponseEntity<CreatorPayoutResponse> rejectPayout(
            @PathVariable Long payoutId,
            @RequestBody(required = false) RejectPaymentRequest body,
            Authentication authentication) {
        String reason = body != null ? body.getReason() : null;
        return ResponseEntity.ok(revenueAndPayoutService.rejectPayout(payoutId, reason, authentication));
    }
}
