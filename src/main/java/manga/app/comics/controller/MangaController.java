package manga.app.comics.controller;

import java.net.URI;
import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import manga.app.comics.dto.MangaResponse;
import manga.app.comics.service.MangaService;

@RestController
@RequestMapping("/api/v1/manga")
public class MangaController {

    private final MangaService mangaService;

    public MangaController(MangaService mangaService) {
        this.mangaService = mangaService;
    }

    @PreAuthorize("hasAnyRole('CREATOR', 'ADMIN')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MangaResponse> createManga(
            @RequestParam("title") String title,
            @RequestParam("author") String author,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "status", defaultValue = "ONGOING") String status,
            @RequestParam("cover") MultipartFile cover,
            Principal principal) {
        MangaResponse savedManga = mangaService.createManga(
                title, author, description, status, cover, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(savedManga);
    }

    @GetMapping
    public ResponseEntity<List<MangaResponse>> getAllManga() {
        return ResponseEntity.ok(mangaService.getAllManga());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MangaResponse> getMangaById(@PathVariable Long id) {
        return ResponseEntity.ok(mangaService.getMangaById(id));
    }

    @GetMapping("/{id}/cover")
    public ResponseEntity<Void> getMangaCover(@PathVariable Long id) {
        String coverUrl = mangaService.getMangaCoverUrl(id);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(coverUrl))
                .build();
    }

    @PreAuthorize("hasAnyRole('CREATOR', 'ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteManga(@PathVariable Long id, Authentication authentication) {
        mangaService.deleteManga(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
