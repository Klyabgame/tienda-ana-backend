package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Imagen subida al almacenamiento externo")
public record ImageUploadResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "uuid", description = "Identificador en StoneStorage")
        String fileId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED,
                description = "URL pública. Inclúyela tal cual en `images` al crear o editar un producto",
                example = "https://storage-app.orealy.xyz/f/6f0c6f0e-8a52-3c1b-9f0e-1a2b3c4d5e6f")
        String url) {
}
