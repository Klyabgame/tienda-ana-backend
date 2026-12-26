package com.tiendaana.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StoragePropertiesTest {

    private static StorageProperties properties(String baseUrl, String apiKey) {
        return new StorageProperties(baseUrl, apiKey, Duration.ofSeconds(3), Duration.ofSeconds(15));
    }

    @Test
    void trailingSlashesAreRemovedSoUrlsNeverHaveADoubleSlash() {
        UUID fileId = UUID.randomUUID();

        assertThat(properties("https://storage.example///", "k").publicUrl(fileId))
                .isEqualTo("https://storage.example/f/" + fileId);
        assertThat(properties(" https://storage.example ", "k").baseUrl()).isEqualTo("https://storage.example");
    }

    @Test
    void recognizesOnlyUrlsOfItsOwnStorageWithAValidFileId() {
        StorageProperties storage = properties("https://storage.example", "k");
        UUID fileId = UUID.randomUUID();

        assertThat(storage.fileIdOf("https://storage.example/f/" + fileId)).contains(fileId);
        assertThat(storage.fileIdOf("https://otro.example/f/" + fileId)).isEmpty();
        assertThat(storage.fileIdOf("https://storage.example/f/no-es-uuid")).isEmpty();
        assertThat(storage.fileIdOf("https://storage.example/f/" + fileId + "/extra")).isEmpty();
        assertThat(storage.fileIdOf("/images/products/a.svg")).isEmpty();
        assertThat(storage.fileIdOf(null)).isEmpty();
    }

    @Test
    void isConfiguredOnlyWithANonBlankKeyAndNeverPrintsIt() {
        assertThat(properties("https://s", "secreto").isConfigured()).isTrue();
        assertThat(properties("https://s", " ").isConfigured()).isFalse();
        assertThat(properties("https://s", null).isConfigured()).isFalse();
        assertThat(properties("https://s", "secreto").toString()).doesNotContain("secreto");
    }
}
