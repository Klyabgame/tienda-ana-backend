package com.tiendaana.infrastructure.adapter.in.web.dto;

import com.tiendaana.domain.model.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Credenciales de acceso")
public record LoginRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ana@boutiqueana.com.pe")
        @NotBlank @Size(max = User.MAX_EMAIL_LENGTH) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "password")
        @NotBlank @Size(max = LoginRequest.MAX_PASSWORD_LENGTH) String password) {

    static final int MAX_PASSWORD_LENGTH = 128;

    @Override
    public String toString() {
        return "LoginRequest[email=%s]".formatted(email);
    }
}
