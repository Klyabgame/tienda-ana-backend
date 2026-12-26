package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Refresh token emitido en el login o en el último refresh")
public record RefreshRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Size(max = RefreshRequest.MAX_TOKEN_LENGTH) String refreshToken) {

    static final int MAX_TOKEN_LENGTH = 200;

    @Override
    public String toString() {
        return "RefreshRequest[]";
    }
}
