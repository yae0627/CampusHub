package com.campushub.campusbackend.infrastructure.image.storage;

import com.campushub.campusbackend.domain.image.model.Image;
import com.campushub.campusbackend.domain.image.service.ImageStorageService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 基于本地文件系统的图片存储服务。
 */
@Service
public class FileSystemImageStorageService implements ImageStorageService {
    private final Path storageDirectory;
    private final String publicBaseUrl;

    /**
     * 构造文件系统图片存储服务，自动创建存储目录（如果不存在）。
     *
     * @param storageDir    图片存储目录路径
     * @param publicBaseUrl 图片对外访问的公共基础 URL
     * @throws IllegalStateException 如果无法创建存储目录
     */
    public FileSystemImageStorageService(
        @Value("${app.image.storage-dir:./uploads/images}") String storageDir,
        @Value("${app.image.public-base-url:/uploads/images}") String publicBaseUrl
    ) {
        this.storageDirectory = Paths.get(Objects.requireNonNull(storageDir, "storageDir cannot be null")).toAbsolutePath().normalize();
        this.publicBaseUrl = normalizePublicBaseUrl(publicBaseUrl);
        try {
            Files.createDirectories(this.storageDirectory);
        } catch (IOException ex) {
            throw new IllegalStateException("failed to create image storage directory", ex);
        }
    }

    /**
     * 存储图片文件到文件系统。
     *
     * @param fileName 原始文件名
     * @param mimeType 图片 MIME 类型
     * @param content  图片文件字节数组
     * @return 图片的访问 URL
     * @throws IllegalStateException 如果文件写入失败
     */
    public String store(String fileName, String mimeType, byte[] content) {
        Objects.requireNonNull(content, "content cannot be null");
        String storedFileName = buildStoredFileName(fileName, mimeType);
        Path target = storageDirectory.resolve(storedFileName).normalize();
        try {
            Files.write(target, content);
        } catch (IOException ex) {
            throw new IllegalStateException("failed to store image file", ex);
        }
        return publicBaseUrl + "/" + storedFileName;
    }

    /**
     * 从文件系统中删除指定图片文件。
     *
     * @param image 图片对象，如果为 null 或 URL 为空则跳过
     * @throws IllegalStateException 如果文件删除失败
     */
    public void delete(Image image) {
        if (image == null || image.getUrl() == null || image.getUrl().isBlank()) {
            return;
        }
        Path target = resolvePathFromUrl(image.getUrl());
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            throw new IllegalStateException("failed to delete image file", ex);
        }
    }

    /**
     * 根据图片访问 URL 解析出文件系统中的目标路径。
     *
     * @param url 图片访问 URL
     * @return 文件系统中的绝对路径
     */
    private Path resolvePathFromUrl(String url) {
        String fileName = extractFileName(url);
        return storageDirectory.resolve(fileName).normalize();
    }

    /**
     * 从 URL 中提取文件名部分，去除查询参数和目录路径。
     *
     * @param url 图片访问 URL
     * @return 提取的文件名
     */
    private String extractFileName(String url) {
        String normalized = url.trim();
        int queryIndex = normalized.indexOf('?');
        if (queryIndex >= 0) {
            normalized = normalized.substring(0, queryIndex);
        }
        int slashIndex = normalized.lastIndexOf('/');
        return slashIndex >= 0 ? normalized.substring(slashIndex + 1) : normalized;
    }

    /**
     * 使用 UUID 和文件扩展名构造唯一的存储文件名。
     *
     * @param fileName 原始文件名
     * @param mimeType 图片 MIME 类型
     * @return 唯一的存储文件名，格式为 UUID.扩展名
     */
    private String buildStoredFileName(String fileName, String mimeType) {
        String extension = resolveExtension(fileName, mimeType);
        return UUID.randomUUID() + "." + extension;
    }

    /**
     * 根据 MIME 类型或原始文件名解析文件扩展名。
     *
     * @param fileName 原始文件名
     * @param mimeType 图片 MIME 类型
     * @return 文件扩展名（小写），无法识别时返回 "img"
     */
    private String resolveExtension(String fileName, String mimeType) {
        String normalizedMimeType = mimeType == null ? "" : mimeType.toLowerCase(Locale.ROOT).trim();
        if (normalizedMimeType.equals("image/jpeg") || normalizedMimeType.equals("image/jpg")) {
            return "jpg";
        }
        if (normalizedMimeType.equals("image/png")) {
            return "png";
        }
        if (normalizedMimeType.equals("image/gif")) {
            return "gif";
        }
        if (normalizedMimeType.equals("image/webp")) {
            return "webp";
        }
        if (normalizedMimeType.equals("image/bmp")) {
            return "bmp";
        }
        if (normalizedMimeType.equals("image/svg+xml")) {
            return "svg";
        }
        String candidate = sanitizeFileName(fileName);
        int dotIndex = candidate.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < candidate.length() - 1) {
            return candidate.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        }
        return "img";
    }

    /**
     * 净化文件名：去除路径信息和特殊字符，仅保留字母、数字、点、下划线和连字符。
     *
     * @param fileName 原始文件名
     * @return 净化后的安全文件名
     */
    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "image";
        }
        String normalized = fileName.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        return baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    /**
     * 规范化公共基础 URL，去除末尾斜杠。
     *
     * @param baseUrl 原始公共基础 URL
     * @return 规范化后的 URL，末尾不含斜杠
     */
    private String normalizePublicBaseUrl(String baseUrl) {
        String value = Objects.requireNonNull(baseUrl, "publicBaseUrl cannot be null").trim();
        if (value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
