package manga.app.comics.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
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
import manga.app.comics.repository.ChapterRepository;
import manga.app.comics.repository.MangaRepository;

@Service
public class ChapterService {

    private final MangaRepository mangaRepository;
    private final ChapterRepository chapterRepository;
    private final ManualPaymentService manualPaymentService;
    private final Path uploadRoot;

    public ChapterService(
            MangaRepository mangaRepository,
            ChapterRepository chapterRepository,
            ManualPaymentService manualPaymentService,
            @Value("${app.upload.dir:uploads/chapters}") String uploadDir) {
        this.mangaRepository = mangaRepository;
        this.chapterRepository = chapterRepository;
        this.manualPaymentService = manualPaymentService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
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

        // Safe UUID filename + Path Traversal Lock
        String uniqueFileName = mangaId + "_ch" + chapterNumber + "_" + UUID.randomUUID() + ".pdf";
        Path targetPath = uploadRoot.resolve(uniqueFileName).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file storage path");
        }

        try {
            Files.createDirectories(uploadRoot);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store PDF file", e);
        }

        // DB Save + Failure par orphan PDF delete
        try {
            ChapterEntity chapter = new ChapterEntity();
            chapter.setManga(manga);
            chapter.setChapterNumber(chapterNumber);
            chapter.setTitle(title.trim());
            chapter.setPdfPath(targetPath.toString());

            ChapterEntity saved = chapterRepository.save(chapter);
            return new ChapterResponse(
                    saved.getId(),
                    manga.getId(),
                    saved.getChapterNumber(),
                    saved.getTitle(),
                    saved.getCreatedAt()
            );
        } catch (Exception e) {
            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException ignored) {
            }
            throw e;
        }
    }

    public List<ChapterResponse> getChaptersByMangaId(Long mangaId) {
        if (!mangaRepository.existsById(mangaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Manga not found");
        }
        return chapterRepository.findByMangaIdOrderByChapterNumberAsc(mangaId)
                .stream()
                .map(ch -> new ChapterResponse(
                        ch.getId(),
                        mangaId,
                        ch.getChapterNumber(),
                        ch.getTitle(),
                        ch.getCreatedAt()
                ))
                .toList();
    }

    public Resource getChapterPdf(Long mangaId, Long chapterId, Authentication authentication) {
        ChapterEntity chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter not found"));

        // Verify chapter actually belongs to requested mangaId
        if (chapter.getManga() == null || !chapter.getManga().getId().equals(mangaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter does not belong to this manga");
        }

        // Dynamic free limit + Manual UPI paywall access guard
        manualPaymentService.verifyChapterAccess(chapter.getManga(), chapter.getChapterNumber(), authentication);

        try {
            Path filePath = Paths.get(chapter.getPdfPath()).toAbsolutePath().normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF file not found on disk");
            }
            return resource;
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

        String pdfPath = chapter.getPdfPath();
        chapterRepository.delete(chapter);
        if (pdfPath != null && !pdfPath.isBlank()) {
            try {
                Files.deleteIfExists(Paths.get(pdfPath).toAbsolutePath().normalize());
            } catch (IOException ignored) {
            }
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