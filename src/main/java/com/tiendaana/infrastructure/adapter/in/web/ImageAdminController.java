package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.application.command.UploadImageCommand;
import com.tiendaana.application.port.in.UploadImageUseCase;
import com.tiendaana.application.result.StoredImage;
import com.tiendaana.infrastructure.adapter.in.web.dto.ImageUploadResponse;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProblemDetailResponse;
import com.tiendaana.infrastructure.config.StorageProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(CatalogApi.ADMIN_PATH + "/images")
@Tag(name = "Administración de imágenes", description = "Subida de imágenes de producto (ADMIN o EDITOR)")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class ImageAdminController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final UploadImageUseCase uploadImage;
    private final StorageProperties storage;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Subir una imagen",
            description = "Valida que sea JPEG o PNG reales, la reduce a un máximo de 1600 px, la recomprime a JPEG y la "
                    + "sube al almacenamiento externo. Devuelve su URL pública para usarla en `images` de un producto.")
    @ApiResponse(responseCode = "201", description = "Imagen subida")
    @ApiResponse(responseCode = "400", description = "Archivo ausente, vacío, no admitido o ilegible",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "413", description = "El archivo supera los 10 MB",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "502", description = "El servicio de imágenes falló o no respondió",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "503", description = "Almacenamiento sin configurar o sin cuota",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public ImageUploadResponse upload(@RequestPart("file") MultipartFile file) throws IOException {
        StoredImage stored = uploadImage.upload(new UploadImageCommand(file.getBytes()));
        return new ImageUploadResponse(stored.fileId().toString(), storage.publicUrl(stored.fileId()));
    }
}
