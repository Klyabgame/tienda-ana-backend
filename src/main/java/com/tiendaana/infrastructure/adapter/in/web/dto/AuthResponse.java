package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Sesión autenticada: access token JWT de corta vida y refresh token de un solo uso")
public record AuthResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Bearer") String tokenType,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "JWT para la cabecera Authorization")
        String accessToken,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "date-time", description = "Expiración del access token (UTC)")
        String accessTokenExpiresAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED,
                description = "Se rota en cada /auth/refresh: guarda siempre el último") String refreshToken,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UserResponse user) {

    @Override
    public String toString() {
        return "AuthResponse[user=%s]".formatted(user);
    }
}
