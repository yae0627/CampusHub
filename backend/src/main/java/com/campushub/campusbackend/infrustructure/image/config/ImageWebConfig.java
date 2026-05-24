package com.campushub.campusbackend.infrustructure.image.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 图片静态资源映射配置。
 */
@Configuration
public class ImageWebConfig implements WebMvcConfigurer {
    private final String publicBaseUrl;
    private final Path storageDirectory;

    public ImageWebConfig(
        @Value("${app.image.storage-dir:./uploads/images}") String storageDir,
        @Value("${app.image.public-base-url:/uploads/images}") String publicBaseUrl
    ) {
        this.storageDirectory = Paths.get(Objects.requireNonNull(storageDir, "storageDir cannot be null")).toAbsolutePath().normalize();
        this.publicBaseUrl = normalizePublicBaseUrl(publicBaseUrl);
    }

    /**
     * 配置图片资源的静态资源处理器映射，将公共 URL 路径映射到本地文件系统目录。
     *
     * @param registry Spring 的资源处理器注册表
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(publicBaseUrl + "/**")
            .addResourceLocations(storageDirectory.toUri().toString());
    }

    /**
     * 规范化公共基础 URL，去除末尾的斜杠。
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

