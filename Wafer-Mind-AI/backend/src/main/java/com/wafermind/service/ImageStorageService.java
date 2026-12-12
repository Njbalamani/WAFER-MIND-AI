package com.wafermind.service;

import com.wafermind.config.WaferMindProperties;
import com.wafermind.web.ApiException;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageStorageService {
    private static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg", "image/webp");

    private final WaferMindProperties properties;
    private Path root;

    public ImageStorageService(WaferMindProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void init() throws IOException {
        root = Path.of(properties.getStorage().getRoot()).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public StoredImage store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("An image file is required.");
        }
        if (file.getSize() > properties.getStorage().getMaxImageBytes()) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "file_too_large",
                    "The image exceeds the configured upload limit.");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw ApiException.badRequest("Only PNG, JPEG or WebP images are accepted.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("The uploaded file could not be read.");
        }
        verifyMagic(bytes, contentType);
        return persist(bytes, safeName(file.getOriginalFilename()), contentType);
    }

    public StoredImage storeSyntheticPng(byte[] bytes, String filename) {
        return persist(bytes, safeName(filename), "image/png");
    }

    public Resource load(String storageKey) {
        Path path = resolve(storageKey);
        if (!Files.isRegularFile(path)) {
            throw ApiException.notFound("Image");
        }
        return new FileSystemResource(path);
    }

    public String contentTypeFor(String storageKey) {
        String lower = storageKey.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/png";
    }

    private StoredImage persist(byte[] bytes, String originalName, String contentType) {
        String extension = extensionFor(contentType);
        String key = LocalDate.now().getYear() + "/" + String.format("%02d", LocalDate.now().getMonthValue())
                + "/" + UUID.randomUUID() + extension;
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "storage_error",
                    "The image could not be stored.");
        }
        return new StoredImage(key, originalName, contentType, bytes.length, sha256(bytes));
    }

    private Path resolve(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_path", "Invalid storage path.");
        }
        return path;
    }

    private String safeName(String original) {
        if (original == null || original.isBlank()) {
            return "upload";
        }
        String cleaned = original.replaceAll("[\\\\/]", "_").replaceAll("[\\r\\n\\t]", "_");
        return cleaned.substring(0, Math.min(cleaned.length(), 200));
    }

    private String extensionFor(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            default -> ".png";
        };
    }

    private void verifyMagic(byte[] bytes, String contentType) {
        if (bytes.length < 12) {
            throw ApiException.badRequest("The image file is too small to be valid.");
        }
        boolean valid = switch (contentType) {
            case "image/png" -> (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
            case "image/jpeg" -> (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8;
            case "image/webp" -> bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F';
            default -> false;
        };
        if (!valid) {
            throw ApiException.badRequest("The file content does not match the declared image type.");
        }
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record StoredImage(String storageKey, String originalFilename, String contentType, long sizeBytes,
                              String sha256) {
    }
}
