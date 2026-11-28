package manga.app.comics.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import manga.app.comics.dto.MangaPaymentStatusResponse;
import manga.app.comics.dto.PaymentRequestResponse;
import manga.app.comics.dto.SubmitUtrRequest;
import manga.app.comics.service.ManualPaymentService;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final ManualPaymentService manualPaymentService;

    public PaymentController(ManualPaymentService manualPaymentService) {
        this.manualPaymentService = manualPaymentService;
    }

    @GetMapping("/status/{mangaId}")
    public ResponseEntity<MangaPaymentStatusResponse> getStatus(
            @PathVariable Long mangaId,
            Authentication authentication) {
        return ResponseEntity.ok(manualPaymentService.getMangaPaymentStatus(mangaId, authentication));
    }

    @PreAuthorize("hasAnyRole('USER', 'CREATOR', 'ADMIN')")
    @PostMapping({ "/submit-utr", "/request-unlock" })
    public ResponseEntity<PaymentRequestResponse> submitUtr(
            @RequestBody SubmitUtrRequest request,
            Authentication authentication) {
        PaymentRequestResponse response = manualPaymentService.submitUtr(
                request != null ? request.getMangaId() : null,
                request != null ? request.getUtrNumber() : null,
                authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/my-requests")
    public ResponseEntity<List<PaymentRequestResponse>> getMyRequests(Authentication authentication) {
        return ResponseEntity.ok(manualPaymentService.getMyRequests(authentication));
    }
}
