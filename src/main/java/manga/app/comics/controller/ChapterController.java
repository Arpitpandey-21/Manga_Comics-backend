package manga.app.comics.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpHeaders;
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

import manga.app.comics.dto.ChapterResponse;
import manga.app.comics.service.ChapterService;
import manga.app.comics.service.ChapterService.ChapterPdfTarget;

@RestController
@RequestMapping("/api/v1/manga")
public class ChapterController {

    private final ChapterService chapterService;

    public ChapterController(ChapterService chapterService) {
        this.chapterService = chapterService;
    }

    // Sirf CREATOR ya ADMIN hi chapter upload kar sakte hain
    @PreAuthorize("hasAnyRole('CREATOR', 'ADMIN')")
    @PostMapping(value = "/{mangaId}/chapters", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ChapterResponse> uploadChapter(
            @PathVariable Long mangaId,
            @RequestParam("chapterNumber") Integer chapterNumber,
            @RequestParam("title") String title,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        ChapterResponse savedChapter = chapterService.uploadChapter(
                mangaId, chapterNumber, title, file, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedChapter);
    }

    // Public: Saare chapters ki list order mein dikhegi
    @GetMapping("/{mangaId}/chapters")
    public ResponseEntity<List<ChapterResponse>> getChapters(
            @PathVariable Long mangaId,
            Authentication authentication) {
        List<ChapterResponse> chapters = chapterService.getChaptersByMangaId(mangaId, authentication);
        return ResponseEntity.ok(chapters);
    }

    // Chapter 1-3 public preview, Chapter 4+ ke liye login required
    @GetMapping("/{mangaId}/chapters/{chapterId}/pdf")
    public ResponseEntity<?> viewChapterPdf(
            @PathVariable Long mangaId,
            @PathVariable Long chapterId,
            Authentication authentication) {
        ChapterPdfTarget target = chapterService.getChapterPdfTarget(mangaId, chapterId, authentication);
        if (target.redirectUrl() != null) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(target.redirectUrl()))
                    .build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"chapter_" + chapterId + ".pdf\"")
                .body(target.resource());
    }

    @PreAuthorize("hasAnyRole('CREATOR', 'ADMIN')")
    @DeleteMapping("/{mangaId}/chapters/{chapterId}")
    public ResponseEntity<Void> deleteChapter(
            @PathVariable Long mangaId,
            @PathVariable Long chapterId,
            Authentication authentication) {
        chapterService.deleteChapter(mangaId, chapterId, authentication);
        return ResponseEntity.noContent().build();
    }
}