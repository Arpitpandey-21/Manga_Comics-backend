package manga.app.comics.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import manga.app.comics.dto.ChapterResponse;
import manga.app.comics.entity.ChapterEntity;
import manga.app.comics.entity.MangaEntity;
import manga.app.comics.exception.LoginRequiredException;
import manga.app.comics.exception.PaymentRequiredException;
import manga.app.comics.repository.ChapterRepository;
import manga.app.comics.repository.MangaRepository;

@Service
public class ChapterService {

    private final MangaRepository mangaRepository;
    private final ChapterRepository chapterRepository;
    private final ManualPaymentService manualPaymentService;
    private final CloudinaryStorageService cloudinaryStorageService;

    public record ChapterPdfTarget(String redirectUrl, Resource resource) {
    }

    public ChapterService(
            MangaRepository mangaRepository,
            ChapterRepository chapterRepository,
            ManualPaymentService manualPaymentService,
            CloudinaryStorageService cloudinaryStorageService) {
        this.mangaRepository = mangaRepository;
        this.chapterRepository = chapterRepository;
        this.manualPaymentService = manualPaymentService;
        this.cloudinaryStorageService = cloudinaryStorageService;
    }

    public ChapterResponse uploadChapter(
            Long mangaId,
            Integer chapterNumber,
            String title,
            MultipartFile file,
            Authentication authentication) {

        if (chapterNumber == null || chapterNumber <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chapter number must be greater than 0");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chapter title is required");
        }

        MangaEntity manga = mangaRepository.findById(mangaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manga not found"));

        // IDOR Check: Sirf manga ka owner creator ya ADMIN hi upload kar sakta hai
        String currentUser = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (!isAdmin && !currentUser.equals(manga.getCreatorUsername())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to upload chapters to this manga");
        }

        // Strict PDF Validation (Extension + Content-Type + Magic Bytes %PDF)
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PDF file is required");
        }
        String originalName = file.getOriginalFilename();
        String contentType = file.getContentType();
        if (!"application/pdf".equalsIgnoreCase(contentType)
                || originalName == null
                || !originalName.toLowerCase().endsWith(".pdf")
                || !hasPdfMagicBytes(file)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only genuine PDF files are allowed");
        }

        String secureUrl = cloudinaryStorageService.uploadChapterPdf(file);

        // DB Save + Failure par orphan Cloudinary PDF delete
        try {
            ChapterEntity chapter = new ChapterEntity();
            chapter.setManga(manga);
            chapter.setChapterNumber(chapterNumber);
            chapter.setTitle(title.trim());
            chapter.setPdfPath(secureUrl);

            ChapterEntity saved = chapterRepository.save(chapter);
            return new ChapterResponse(
                    saved.getId(),
                    manga.getId(),
                    saved.getChapterNumber(),
                    saved.getTitle(),
                    saved.getCreatedAt(),
                    saved.getPdfPath());
        } catch (Exception e) {
            cloudinaryStorageService.deleteByUrl(secureUrl);
            throw e;
        }
    }

    public List<ChapterResponse> getChaptersByMangaId(Long mangaId) {
        return getChaptersByMangaId(mangaId, null);
    }

    public List<ChapterResponse> getChaptersByMangaId(Long mangaId, Authentication authentication) {
        MangaEntity manga = mangaRepository.findById(mangaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manga not found"));

        return chapterRepository.findByMangaIdOrderByChapterNumberAsc(mangaId)
                .stream()
                .map(ch -> new ChapterResponse(
                        ch.getId(),
                        mangaId,
                        ch.getChapterNumber(),
                        ch.getTitle(),
                        ch.getCreatedAt(),
                        resolveAccessiblePdfUrl(manga, ch, authentication)))
                .toList();
    }

    public ChapterPdfTarget getChapterPdfTarget(Long mangaId, Long chapterId, Authentication authentication) {
        ChapterEntity chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter not found"));

        // Verify chapter actually belongs to requested mangaId
        if (chapter.getManga() == null || !chapter.getManga().getId().equals(mangaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter does not belong to this manga");
        }

        // Dynamic free limit + Manual UPI paywall access guard
        manualPaymentService.verifyChapterAccess(chapter.getManga(), chapter.getChapterNumber(), authentication);

        String pdfLocation = chapter.getPdfPath();
        if (CloudinaryStorageService.isHttpUrl(pdfLocation)) {
            return new ChapterPdfTarget(pdfLocation.trim(), null);
        }

        if (pdfLocation == null || pdfLocation.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF file not found");
        }

        try {
            Path filePath = Paths.get(pdfLocation).toAbsolutePath().normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF file not found");
            }
            return new ChapterPdfTarget(null, resource);
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Invalid file path", e);
        }
    }

    @Transactional
    public void deleteChapter(Long mangaId, Long chapterId, Authentication authentication) {
        ChapterEntity chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter not found"));

        if (chapter.getManga() == null || !chapter.getManga().getId().equals(mangaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter does not belong to this manga");
        }

        String currentUser = authentication != null ? authentication.getName() : null;
        boolean isAdmin = authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (!isAdmin && (currentUser == null || !currentUser.equals(chapter.getManga().getCreatorUsername()))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to delete this chapter");
        }

        String pdfUrl = chapter.getPdfPath();
        chapterRepository.delete(chapter);
        cloudinaryStorageService.deleteByUrl(pdfUrl);
    }

    private String resolveAccessiblePdfUrl(
            MangaEntity manga,
            ChapterEntity chapter,
            Authentication authentication) {
        if (!CloudinaryStorageService.isHttpUrl(chapter.getPdfPath())) {
            return null;
        }
        try {
            manualPaymentService.verifyChapterAccess(manga, chapter.getChapterNumber(), authentication);
            return chapter.getPdfPath().trim();
        } catch (LoginRequiredException | PaymentRequiredException ex) {
            return null;
        }
    }

    private boolean hasPdfMagicBytes(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[4];
            int bytesRead = is.read(header);
            return bytesRead == 4
                    && header[0] == 0x25 // '%'
                    && header[1] == 0x50 // 'P'
                    && header[2] == 0x44 // 'D'
                    && header[3] == 0x46; // 'F'
        } catch (IOException e) {
            return false;
        }
    }
}
