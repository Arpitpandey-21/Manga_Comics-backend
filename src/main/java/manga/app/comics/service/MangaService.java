package manga.app.comics.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import manga.app.comics.dto.MangaResponse;
import manga.app.comics.entity.ChapterEntity;
import manga.app.comics.entity.MangaEntity;
import manga.app.comics.entity.MangaStatus;
import manga.app.comics.repository.ChapterRepository;
import manga.app.comics.repository.MangaRepository;

@Service
public class MangaService {

    private static final long MAX_COVER_SIZE_BYTES = 5L * 1024 * 1024;

    private final MangaRepository mangaRepository;
    private final ChapterRepository chapterRepository;
    private final CloudinaryStorageService cloudinaryStorageService;

    public MangaService(
            MangaRepository mangaRepository,
            ChapterRepository chapterRepository,
            CloudinaryStorageService cloudinaryStorageService) {
        this.mangaRepository = mangaRepository;
        this.chapterRepository = chapterRepository;
        this.cloudinaryStorageService = cloudinaryStorageService;
    }

    @Transactional
    public MangaResponse createManga(
            String title,
            String author,
            String description,
            String statusRaw,
            MultipartFile cover,
            String creatorEmail) {

        if (creatorEmail == null || creatorEmail.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Creator authentication required");
        }
        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Manga title is required");
        }
        if (author == null || author.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Author name is required");
        }

        MangaStatus status = parseStatus(statusRaw);
        validateCoverImage(cover);

        String secureUrl = cloudinaryStorageService.uploadCoverImage(cover);

        try {
            MangaEntity manga = new MangaEntity();
            manga.setTitle(title.trim());
            manga.setAuthor(author.trim());
            manga.setDescription(description != null && !description.isBlank() ? description.trim() : null);
            manga.setCreatorUsername(creatorEmail);
            manga.setStatus(status);
            manga.setCoverImageUrl(secureUrl);
            manga.setCoverPath(secureUrl);

            MangaEntity savedManga = mangaRepository.save(manga);
            return mapToDto(savedManga, 0L);
        } catch (Exception e) {
            cloudinaryStorageService.deleteByUrl(secureUrl);
            throw e;
        }
    }

    public List<MangaResponse> getAllManga() {
        return mapListWithChapterCounts(mangaRepository.findAllByOrderByCreatedAtDesc());
    }

    public List<MangaResponse> getCreatorManga(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        List<MangaEntity> series = hasRoleAdmin(authentication)
                ? mangaRepository.findAllByOrderByCreatedAtDesc()
                : mangaRepository.findByCreatorUsernameOrderByCreatedAtDesc(authentication.getName());
        return mapListWithChapterCounts(series);
    }

    public MangaResponse getMangaById(Long id) {
        MangaEntity manga = mangaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manga not found"));
        long count = chapterRepository.countByMangaId(id);
        return mapToDto(manga, count);
    }

    public String getMangaCoverUrl(Long id) {
        MangaEntity manga = mangaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manga not found"));

        String coverUrl = resolveDirectCoverUrl(manga);
        if (!CloudinaryStorageService.isHttpUrl(coverUrl)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cover image not found");
        }
        return coverUrl.trim();
    }

    @Transactional
    public void deleteManga(Long id, Authentication authentication) {
        MangaEntity manga = mangaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manga not found"));

        String currentUser = authentication != null ? authentication.getName() : null;
        if (!hasRoleAdmin(authentication) && (currentUser == null || !currentUser.equals(manga.getCreatorUsername()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to delete this manga");
        }

        List<ChapterEntity> chapters = chapterRepository.findByMangaIdOrderByChapterNumberAsc(id);
        List<String> pdfUrls = chapters.stream().map(ChapterEntity::getPdfPath).toList();
        String coverUrl = resolveDirectCoverUrl(manga);

        chapterRepository.deleteAll(chapters);
        mangaRepository.delete(manga);

        pdfUrls.forEach(cloudinaryStorageService::deleteByUrl);
        cloudinaryStorageService.deleteByUrl(coverUrl);
    }

    private List<MangaResponse> mapListWithChapterCounts(List<MangaEntity> mangaList) {
        if (mangaList.isEmpty()) {
            return List.of();
        }
        List<Long> ids = mangaList.stream().map(MangaEntity::getId).toList();
        Map<Long, Long> countsByMangaId = new HashMap<>();
        for (Object[] row : chapterRepository.countChaptersByMangaIds(ids)) {
            countsByMangaId.put((Long) row[0], (Long) row[1]);
        }
        return mangaList.stream()
                .map(m -> mapToDto(m, countsByMangaId.getOrDefault(m.getId(), 0L)))
                .toList();
    }

    private MangaStatus parseStatus(String statusRaw) {
        if (statusRaw == null || statusRaw.isBlank()) {
            return MangaStatus.ONGOING;
        }
        try {
            return MangaStatus.valueOf(statusRaw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid manga status. Allowed values: ONGOING, COMPLETED");
        }
    }

    private void validateCoverImage(MultipartFile cover) {
        if (cover == null || cover.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cover image file is required");
        }
        if (cover.getSize() > MAX_COVER_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cover image must be 5 MB or smaller");
        }

        String contentType = cover.getContentType() != null
                ? cover.getContentType().trim().toLowerCase(Locale.ROOT)
                : "";

        byte[] header = new byte[12];
        int bytesRead;
        try (InputStream is = cover.getInputStream()) {
            bytesRead = is.readNBytes(header, 0, header.length);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read cover image", e);
        }

        if ("image/jpeg".equals(contentType) && isJpegMagicBytes(header, bytesRead)) {
            return;
        }
        if ("image/png".equals(contentType) && isPngMagicBytes(header, bytesRead)) {
            return;
        }
        if ("image/webp".equals(contentType) && isWebpMagicBytes(header, bytesRead)) {
            return;
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only valid JPEG, PNG, or WebP cover images are allowed");
    }

    private boolean isJpegMagicBytes(byte[] bytes, int len) {
        return len >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean isPngMagicBytes(byte[] bytes, int len) {
        return len >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
    }

    private boolean isWebpMagicBytes(byte[] bytes, int len) {
        return len >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
    }

    private boolean hasRoleAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private String resolveDirectCoverUrl(MangaEntity manga) {
        if (CloudinaryStorageService.isHttpUrl(manga.getCoverImageUrl())) {
            return manga.getCoverImageUrl().trim();
        }
        if (CloudinaryStorageService.isHttpUrl(manga.getCoverPath())) {
            return manga.getCoverPath().trim();
        }
        return manga.getCoverImageUrl();
    }

    private MangaResponse mapToDto(MangaEntity manga, long chapterCount) {
        MangaResponse response = new MangaResponse();
        response.setId(manga.getId());
        response.setTitle(manga.getTitle());
        response.setAuthor(manga.getAuthor());
        response.setDescription(manga.getDescription());
        response.setCreatorUsername(manga.getCreatorUsername());
        response.setCoverImageUrl(resolveDirectCoverUrl(manga));
        response.setStatus(manga.getStatus());
        response.setChapterCount(chapterCount);
        response.setCreatedAt(manga.getCreatedAt());
        response.setUpdatedAt(manga.getUpdatedAt());
        return response;
    }
}
