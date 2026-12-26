package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Categoría del catálogo")
public record CategoryResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Identificador único", format = "uuid",
                example = "6f0c6f0e-8a52-3c1b-9f0e-1a2b3c4d5e6f") String id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Identificador legible usado en URLs y filtros", example = "colonias") String slug,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Nombre para mostrar", example = "Colonias") String name) {
}
