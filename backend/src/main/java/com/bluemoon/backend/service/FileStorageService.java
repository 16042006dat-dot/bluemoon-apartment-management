package com.bluemoon.backend.service;

import com.bluemoon.backend.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Lưu trữ file ảnh trên ổ đĩa trong thư mục image/ (tách khỏi Database):
 * - image/avatars/        : ảnh đại diện người dùng
 * - image/payment-proofs/ : ảnh chứng từ chuyển khoản cư dân tải lên
 */
@Slf4j
@Service
public class FileStorageService {

    public static final String AVATARS_FOLDER = "avatars";
    public static final String PAYMENT_PROOFS_FOLDER = "payment-proofs";
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024; // 5MB

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final Path rootDir;

    public FileStorageService(@Value("${bluemoon.storage.image-dir:}") String configuredDir) {
        this.rootDir = resolveRootDir(configuredDir);
        try {
            Files.createDirectories(this.rootDir.resolve(AVATARS_FOLDER));
            Files.createDirectories(this.rootDir.resolve(PAYMENT_PROOFS_FOLDER));
            log.info("Thư mục lưu ảnh BlueMoon: {}", this.rootDir);
        } catch (IOException e) {
            throw new IllegalStateException("Không tạo được thư mục lưu ảnh: " + this.rootDir, e);
        }
    }

    public Path getRootDir() {
        return rootDir;
    }

    /** Lưu file ảnh vào thư mục con tương ứng và trả về đường dẫn URL (/images/...). */
    public String storeImage(MultipartFile file, String folder, String prefix) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn file ảnh để tải lên");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Dung lượng ảnh tối đa là 5MB");
        }
        String ext = resolveExtension(file);
        String filename = prefix + "_" + System.currentTimeMillis() + "_"
                + UUID.randomUUID().toString().substring(0, 8) + ext;

        Path targetDir = rootDir.resolve(folder).normalize();
        Path targetFile = targetDir.resolve(filename).normalize();
        if (!targetFile.startsWith(targetDir)) {
            throw new BadRequestException("Tên file không hợp lệ");
        }

        try {
            Files.createDirectories(targetDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("Lưu ảnh {} thất bại: {}", targetFile, e.getMessage());
            throw new BadRequestException("Không lưu được file ảnh lên máy chủ");
        }
        return "/images/" + folder + "/" + filename;
    }

    /** Xóa file ảnh cũ trên ổ đĩa nếu đường dẫn thuộc thư mục /images/. */
    public void deleteIfLocal(String urlPath) {
        if (urlPath == null || !urlPath.startsWith("/images/")) {
            return;
        }
        String relative = urlPath.substring("/images/".length());
        Path file = rootDir.resolve(relative).normalize();
        if (!file.startsWith(rootDir)) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Không xóa được ảnh cũ {}: {}", file, e.getMessage());
        }
    }

    private static String resolveExtension(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null) {
            String normalized = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
            String mapped = ALLOWED_CONTENT_TYPES.get(normalized);
            if (mapped != null) {
                return mapped;
            }
        }
        String original = file.getOriginalFilename();
        if (original != null) {
            String lower = original.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return ".jpg";
            if (lower.endsWith(".png")) return ".png";
            if (lower.endsWith(".webp")) return ".webp";
            if (lower.endsWith(".gif")) return ".gif";
        }
        throw new BadRequestException("Chỉ hỗ trợ file ảnh định dạng JPG, PNG, WebP hoặc GIF");
    }

    private static Path resolveRootDir(String configuredDir) {
        if (configuredDir != null && !configuredDir.isBlank()) {
            return Path.of(configuredDir).toAbsolutePath().normalize();
        }
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if ("backend".equalsIgnoreCase(cwd.getFileName().toString())) {
            return cwd.getParent().resolve("image").normalize();
        }
        return cwd.resolve("image").normalize();
    }
}
