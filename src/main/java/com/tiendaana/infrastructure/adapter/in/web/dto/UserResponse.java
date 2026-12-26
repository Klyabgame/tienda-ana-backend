package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Usuario administrativo")
public record UserResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "uuid") String id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ana@boutiqueana.com.pe") String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Ana Gómez") String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, allowableValues = {"ADMIN", "EDITOR"}) String role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "date-time", example = "2026-01-10T00:00:00Z")
        String createdAt) {
}
