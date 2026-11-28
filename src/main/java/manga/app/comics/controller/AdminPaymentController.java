package manga.app.comics.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import manga.app.comics.dto.PaymentConfigResponse;
import manga.app.comics.dto.PaymentRequestResponse;
import manga.app.comics.dto.RejectPaymentRequest;
import manga.app.comics.dto.UpdatePaymentConfigRequest;
import manga.app.comics.service.ManualPaymentService;

@RestController
@RequestMapping("/api/admin/payments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final ManualPaymentService manualPaymentService;

    public AdminPaymentController(ManualPaymentService manualPaymentService) {
        this.manualPaymentService = manualPaymentService;
    }

    @GetMapping("/requests")
    public ResponseEntity<List<PaymentRequestResponse>> getRequests(
            @RequestParam(value = "status", defaultValue = "PENDING") String status) {
        return ResponseEntity.ok(manualPaymentService.getAdminRequests(status));
    }

    @PostMapping("/requests/{requestId}/approve")
    public ResponseEntity<PaymentRequestResponse> approveRequest(
            @PathVariable Long requestId,
            Authentication authentication) {
        return ResponseEntity.ok(manualPaymentService.approveRequest(requestId, authentication));
    }

    @PostMapping("/requests/{requestId}/reject")
    public ResponseEntity<PaymentRequestResponse> rejectRequest(
            @PathVariable Long requestId,
            @RequestBody(required = false) RejectPaymentRequest body,
            Authentication authentication) {
        String reason = body != null ? body.getReason() : null;
        return ResponseEntity.ok(manualPaymentService.rejectRequest(requestId, reason, authentication));
    }

    @GetMapping("/config")
    public ResponseEntity<PaymentConfigResponse> getConfig() {
        return ResponseEntity.ok(manualPaymentService.getConfig());
    }

    @PatchMapping("/config")
    public ResponseEntity<PaymentConfigResponse> updateConfig(@RequestBody UpdatePaymentConfigRequest request) {
        return ResponseEntity.ok(manualPaymentService.updateConfig(request));
    }
}
