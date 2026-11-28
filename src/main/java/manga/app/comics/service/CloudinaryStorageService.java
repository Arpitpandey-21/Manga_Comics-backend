package manga.app.comics.service;

import java.io.IOException;
import java.net.URI;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Service
public class CloudinaryStorageService {

    private static final Logger logger = LoggerFactory.getLogger(CloudinaryStorageService.class);
    private static final String COVERS_FOLDER = "flipleaf/covers";
    private static final String CHAPTERS_FOLDER = "flipleaf/chapters";

    private final Cloudinary cloudinary;

    public CloudinaryStorageService(
            @Value("${cloudinary.cloud-name:${CLOUDINARY_CLOUD_NAME:}}") String cloudName,
            @Value("${cloudinary.api-key:${CLOUDINARY_API_KEY:}}") String apiKey,
            @Value("${cloudinary.api-secret:${CLOUDINARY_API_SECRET:}}") String apiSecret) {
        if (isBlank(cloudName) || isBlank(apiKey) || isBlank(apiSecret)) {
            this.cloudinary = null;
            logger.warn("Cloudinary credentials are not fully configured; media uploads will fail until set");
        } else {
            this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                    "cloud_name", cloudName.trim(),
                    "api_key", apiKey.trim(),
                    "api_secret", apiSecret.trim(),
                    "secure", true));
        }
    }

    /**
     * Uploads a validated manga cover image to Cloudinary under flipleaf/covers.
     */
    public String uploadCoverImage(MultipartFile file) {
        return uploadFile(file, COVERS_FOLDER, "image", "Failed to upload cover image to Cloudinary");
    }

    /**
     * Uploads a validated chapter PDF to Cloudinary under flipleaf/chapters.
     */
    public String uploadChapterPdf(MultipartFile file) {
        return uploadFile(file, CHAPTERS_FOLDER, "auto", "Failed to upload chapter PDF to Cloudinary");
    }

    /**
     * Deletes a Cloudinary asset by its public ID.
     */
    public void deleteFile(String publicId) {
        if (cloudinary == null || isBlank(publicId)) {
            return;
        }
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap("resource_type", "image"));
            if ("not found".equals(result.get("result"))) {
                cloudinary.uploader().destroy(
                        publicId,
                        ObjectUtils.asMap("resource_type", "raw"));
            }
        } catch (Exception e) {
            logger.warn("Failed to delete Cloudinary asset {}", publicId, e);
        }
    }

    /**
     * Extracts resource type and public ID from a Cloudinary URL and deletes the asset.
     */
    public void deleteByUrl(String fileUrl) {
        if (cloudinary == null || !isHttpUrl(fileUrl)) {
            return;
        }
        try {
            String path = URI.create(fileUrl.trim()).getPath();
            if (path == null) {
                return;
            }
            int uploadIdx = path.indexOf("/upload/");
            if (uploadIdx < 0) {
                return;
            }
            String beforeUpload = path.substring(0, uploadIdx);
            int lastSlash = beforeUpload.lastIndexOf('/');
            String resourceType = lastSlash >= 0 ? beforeUpload.substring(lastSlash + 1) : "image";
            String afterUpload = path.substring(uploadIdx + "/upload/".length());
            if (afterUpload.matches("^v\\d+/.*")) {
                afterUpload = afterUpload.substring(afterUpload.indexOf('/') + 1);
            }
            String publicId = afterUpload;
            if (!"raw".equals(resourceType)) {
                int dotIdx = publicId.lastIndexOf('.');
                int slashIdx = publicId.lastIndexOf('/');
                if (dotIdx > slashIdx) {
                    publicId = publicId.substring(0, dotIdx);
                }
            }
            if (!isBlank(publicId)) {
                cloudinary.uploader().destroy(
                        publicId,
                        ObjectUtils.asMap("resource_type", resourceType));
            }
        } catch (Exception e) {
            logger.warn("Failed to delete Cloudinary asset for URL {}", fileUrl, e);
        }
    }

    public static boolean isHttpUrl(String value) {
        if (value == null) {
            return false;
        }
        String trimmed = value.trim();
        return trimmed.startsWith("https://") || trimmed.startsWith("http://");
    }

    private String uploadFile(MultipartFile file, String folder, String resourceType, String failureMessage) {
        if (cloudinary == null) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Cloudinary storage is not configured");
        }
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file is required");
        }
        try {
            Map<?, ?> uploadResult = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", folder,
                            "resource_type", resourceType,
                            "unique_filename", true));
            Object secureUrl = uploadResult.get("secure_url");
            if (secureUrl == null || secureUrl.toString().isBlank()) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, failureMessage);
            }
            return secureUrl.toString();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (IOException e) {
            logger.error("{}: {}", failureMessage, e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, failureMessage, e);
        } catch (Exception e) {
            logger.error("{}: {}", failureMessage, e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, failureMessage, e);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
