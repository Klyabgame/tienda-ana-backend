package com.tiendaana.infrastructure.adapter.out.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.tiendaana.application.result.StoredImage;
import com.tiendaana.domain.exception.ImageStorageException;
import com.tiendaana.domain.exception.ImageStorageException.Reason;
import com.tiendaana.infrastructure.config.StorageProperties;
import java.io.IOException;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class StoneStorageClientTest {

    private static final String API_KEY = "clave-super-secreta";
    private static final String BASE = "https://storage.example";
    private static final UUID FILE_ID = UUID.fromString("6f0c6f0e-8a52-4c1b-9f0e-1a2b3c4d5e6f");

    private MockRestServiceServer server;
    private StoneStorageClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        client = clientWith(API_KEY, builder.build());
    }

    private StoneStorageClient clientWith(String apiKey, RestClient restClient) {
        StorageProperties properties = new StorageProperties(BASE, apiKey, Duration.ofSeconds(3), Duration.ofSeconds(15));
        return new StoneStorageClient(properties, restClient, JsonMapper.builder().build());
    }

    private StoredImage upload() {
        return client.upload(new byte[] {1, 2, 3}, "foto.jpg", "image/jpeg", "/product");
    }

    @Test
    void sendsTheKeyHeaderAndMultipartFileAndFolderThenReadsTheFileId() {
        server.expect(requestTo(BASE + "/api/v1/storage/upload"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-API-KEY", API_KEY))
                .andExpect(header("Content-Type", startsWith("multipart/form-data")))
                .andExpect(content().string(containsString("name=\"file\"; filename=\"foto.jpg\"")))
                .andExpect(content().string(containsString("name=\"path\"")))
                .andExpect(content().string(containsString("/product")))
                .andRespond(withSuccess(
                        "{\"success\":true,\"message\":\"ok\",\"data\":{\"id\":\"%s\"},\"error\":null}".formatted(FILE_ID),
                        MediaType.APPLICATION_JSON));

        assertThat(upload().fileId()).isEqualTo(FILE_ID);
        server.verify();
    }

    @Test
    void acceptsTheFileIdInOtherCommonShapes() {
        server.expect(requestTo(BASE + "/api/v1/storage/upload")).andRespond(withSuccess(
                "{\"success\":true,\"data\":{\"fileId\":\"%s\"}}".formatted(FILE_ID), MediaType.APPLICATION_JSON));
        assertThat(upload().fileId()).isEqualTo(FILE_ID);

        server.reset();
        server.expect(requestTo(BASE + "/api/v1/storage/upload")).andRespond(withSuccess(
                "{\"success\":true,\"data\":{\"url\":\"%s/f/%s\"}}".formatted(BASE, FILE_ID),
                MediaType.APPLICATION_JSON));
        assertThat(upload().fileId()).isEqualTo(FILE_ID);
    }

    @Test
    void mapsEachServiceErrorToItsReason() {
        assertFailure(HttpStatus.UNAUTHORIZED, "{\"success\":false,\"error\":{\"code\":\"UNAUTHORIZED\"}}",
                Reason.UNAUTHORIZED);
        assertFailure(HttpStatus.CONTENT_TOO_LARGE, "{\"success\":false,\"error\":{\"code\":\"QUOTA_EXCEEDED\"}}",
                Reason.QUOTA_EXCEEDED);
        assertFailure(HttpStatus.INTERNAL_SERVER_ERROR, "{\"success\":false,\"error\":{\"code\":\"STORAGE_ERROR\"}}",
                Reason.UNAVAILABLE);
        assertFailure(HttpStatus.BAD_GATEWAY, "<html>nginx</html>", Reason.UNAVAILABLE);
        assertFailure(HttpStatus.SERVICE_UNAVAILABLE, "", Reason.UNAVAILABLE);
    }

    @Test
    void aSuccessfulResponseWithoutAFileIdIsAFailure() {
        server.expect(requestTo(BASE + "/api/v1/storage/upload")).andRespond(withSuccess(
                "{\"success\":true,\"data\":{\"nombre\":\"x\"}}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(this::upload).isInstanceOfSatisfying(ImageStorageException.class,
                exception -> assertThat(exception.reason()).isEqualTo(Reason.UNAVAILABLE));
    }

    @Test
    void networkFailuresBecomeUnavailable() {
        server.expect(requestTo(BASE + "/api/v1/storage/upload"))
                .andRespond(request -> {
                    throw new IOException("connection reset " + API_KEY);
                });

        assertThatThrownBy(this::upload).isInstanceOfSatisfying(ImageStorageException.class, exception -> {
            assertThat(exception.reason()).isEqualTo(Reason.UNAVAILABLE);
            assertThat(exception.getMessage()).doesNotContain(API_KEY);
        });
    }

    @Test
    void withoutAKeyItFailsBeforeCallingTheService() {
        StoneStorageClient unconfigured = clientWith("", RestClient.builder().baseUrl(BASE).build());

        assertThatThrownBy(() -> unconfigured.upload(new byte[] {1}, "a.jpg", "image/jpeg", "/product"))
                .isInstanceOfSatisfying(ImageStorageException.class,
                        exception -> assertThat(exception.reason()).isEqualTo(Reason.NOT_CONFIGURED));
        server.verify();
    }

    private void assertFailure(HttpStatus status, String body, Reason expected) {
        server.reset();
        server.expect(requestTo(BASE + "/api/v1/storage/upload"))
                .andRespond(withStatus(status).body(body).contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(this::upload).isInstanceOfSatisfying(ImageStorageException.class, exception -> {
            assertThat(exception.reason()).as(status.toString()).isEqualTo(expected);
            assertThat(exception.getMessage()).doesNotContain(API_KEY);
        });
    }
}
