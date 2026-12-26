package com.tiendaana.infrastructure.adapter.out.storage;

import com.tiendaana.application.port.out.ImageStoragePort;
import com.tiendaana.application.result.StoredImage;
import com.tiendaana.domain.exception.ImageStorageException;
import com.tiendaana.domain.exception.ImageStorageException.Reason;
import com.tiendaana.infrastructure.config.StorageProperties;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
public class StoneStorageClient implements ImageStoragePort {

    static final String UPLOAD_PATH = "/api/v1/storage/upload";
    static final String API_KEY_HEADER = "X-API-KEY";
    private static final String UNAVAILABLE_MESSAGE = "El servicio de imágenes no está disponible";
    private static final List<String> FILE_ID_FIELDS = List.of("fileId", "file_id", "id", "uuid");
    private static final List<String> URL_FIELDS = List.of("url", "publicUrl", "public_url");
    private static final Pattern UUID_IN_TEXT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final StorageProperties properties;
    private final RestClient restClient;
    private final JsonMapper jsonMapper;

    public StoneStorageClient(StorageProperties properties, RestClient stoneStorageRestClient, JsonMapper jsonMapper) {
        this.properties = properties;
        this.restClient = stoneStorageRestClient;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public StoredImage upload(byte[] content, String filename, String contentType, String folder) {
        if (!properties.isConfigured()) {
            throw new ImageStorageException(Reason.NOT_CONFIGURED, "El almacenamiento de imágenes no está configurado");
        }
        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(MediaType.parseMediaType(contentType));
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(new NamedResource(content, filename), fileHeaders));
        body.add("path", folder);
        try {
            return restClient.post()
                    .uri(UPLOAD_PATH)
                    .header(API_KEY_HEADER, properties.apiKey())
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .exchange((request, response) ->
                            readResult(response.getStatusCode(), response.getBody().readAllBytes()));
        } catch (ResourceAccessException exception) {
            log.error("No se pudo contactar con StoneStorage: {}", exception.getMessage());
            throw new ImageStorageException(Reason.UNAVAILABLE, UNAVAILABLE_MESSAGE);
        }
    }

    private StoredImage readResult(HttpStatusCode status, byte[] responseBody) {
        JsonNode root = parse(responseBody);
        if (status.is2xxSuccessful() && root != null && root.path("success").asBoolean(true)) {
            return new StoredImage(extractFileId(root.path("data"), status));
        }
        String code = root == null ? "" : root.path("error").path("code").asString("");
        log.error("StoneStorage rechazó la subida: status={} code={}", status.value(), code);
        throw new ImageStorageException(reasonOf(status, code), messageOf(reasonOf(status, code)));
    }

    private JsonNode parse(byte[] responseBody) {
        try {
            return responseBody.length == 0 ? null : jsonMapper.readTree(responseBody);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static UUID extractFileId(JsonNode data, HttpStatusCode status) {
        for (String field : FILE_ID_FIELDS) {
            UUID fileId = toUuid(data.path(field).asString(""));
            if (fileId != null) {
                return fileId;
            }
        }
        for (String field : URL_FIELDS) {
            Matcher matcher = UUID_IN_TEXT.matcher(data.path(field).asString(""));
            if (matcher.find()) {
                return UUID.fromString(matcher.group());
            }
        }
        log.error("Respuesta de StoneStorage sin identificador de archivo (status={})", status.value());
        throw new ImageStorageException(Reason.UNAVAILABLE, UNAVAILABLE_MESSAGE);
    }

    private static UUID toUuid(String value) {
        return UUID_IN_TEXT.matcher(value).matches() ? UUID.fromString(value) : null;
    }

    private static Reason reasonOf(HttpStatusCode status, String code) {
        if ("QUOTA_EXCEEDED".equals(code) || status.value() == 413) {
            return Reason.QUOTA_EXCEEDED;
        }
        if ("UNAUTHORIZED".equals(code) || status.value() == 401 || status.value() == 403) {
            return Reason.UNAUTHORIZED;
        }
        return Reason.UNAVAILABLE;
    }

    private static String messageOf(Reason reason) {
        return switch (reason) {
            case QUOTA_EXCEEDED -> "El almacenamiento de imágenes está lleno";
            case UNAUTHORIZED, UNAVAILABLE, NOT_CONFIGURED -> UNAVAILABLE_MESSAGE;
        };
    }

    private static final class NamedResource extends ByteArrayResource {

        private final String filename;

        NamedResource(byte[] content, String filename) {
            super(content);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
