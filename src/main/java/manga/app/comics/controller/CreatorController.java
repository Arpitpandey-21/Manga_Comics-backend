package manga.app.comics.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import manga.app.comics.dto.CreatePayoutRequest;
import manga.app.comics.dto.CreatorMangaPricingResponse;
import manga.app.comics.dto.CreatorPayoutResponse;
import manga.app.comics.dto.CreatorRevenueResponse;
import manga.app.comics.dto.MangaResponse;
import manga.app.comics.dto.UpdateCreatorMangaPricingRequest;
import manga.app.comics.service.MangaService;
import manga.app.comics.service.RevenueAndPayoutService;

@RestController
@RequestMapping("/api/creator")
@PreAuthorize("hasAnyRole('CREATOR', 'ADMIN')")
public class CreatorController {

    private final MangaService mangaService;
    private final RevenueAndPayoutService revenueAndPayoutService;

    public CreatorController(MangaService mangaService, RevenueAndPayoutService revenueAndPayoutService) {
        this.mangaService = mangaService;
        this.revenueAndPayoutService = revenueAndPayoutService;
    }

    @GetMapping("/manga")
    public ResponseEntity<List<MangaResponse>> getMySeries(Authentication authentication) {
        return ResponseEntity.ok(mangaService.getCreatorManga(authentication));
    }

    @PatchMapping("/manga/{mangaId}/pricing")
    public ResponseEntity<CreatorMangaPricingResponse> updateMangaPricing(
            @PathVariable Long mangaId,
            @RequestBody UpdateCreatorMangaPricingRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(revenueAndPayoutService.updateCreatorMangaPricing(mangaId, request, authentication));
    }

    @GetMapping("/revenue")
    public ResponseEntity<CreatorRevenueResponse> getRevenue(Authentication authentication) {
        return ResponseEntity.ok(revenueAndPayoutService.getCreatorRevenue(authentication));
    }

    @PostMapping("/payouts/request")
    public ResponseEntity<CreatorPayoutResponse> requestPayout(
            @RequestBody(required = false) CreatePayoutRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(revenueAndPayoutService.requestCreatorPayout(request, authentication));
    }
}
