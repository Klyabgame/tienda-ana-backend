package com.tiendaana.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
        @NotBlank String baseUrl, String apiKey, @NotNull Duration connectTimeout, @NotNull Duration readTimeout) {

    private static final String FILE_PATH = "/f/";
    private static final Pattern UUID_FORMAT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public StorageProperties {
        if (baseUrl != null) {
            baseUrl = baseUrl.strip().replaceAll("/+$", "");
        }
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String publicUrl(UUID fileId) {
        return baseUrl + FILE_PATH + fileId;
    }

    public Optional<UUID> fileIdOf(String url) {
        String prefix = baseUrl + FILE_PATH;
        if (url == null || !url.startsWith(prefix)) {
            return Optional.empty();
        }
        String candidate = url.substring(prefix.length());
        return UUID_FORMAT.matcher(candidate).matches() ? Optional.of(UUID.fromString(candidate)) : Optional.empty();
    }

    @Override
    public String toString() {
        return "StorageProperties[baseUrl=%s]".formatted(baseUrl);
    }
}
