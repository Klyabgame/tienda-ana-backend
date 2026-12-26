package com.tiendaana.infrastructure.adapter.in.web.dto;

import com.tiendaana.application.command.RegisterUserCommand;
import com.tiendaana.domain.model.Role;
import com.tiendaana.domain.model.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para registrar un usuario administrativo")
public record RegisterRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "editor@boutiqueana.com.pe")
        @NotBlank @Email @Size(max = User.MAX_EMAIL_LENGTH) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "María Pérez")
        @NotBlank @Size(max = User.MAX_NAME_LENGTH) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, format = "password", minLength = 10, maxLength = 72)
        @NotBlank @Size(min = User.MIN_PASSWORD_LENGTH, max = User.MAX_PASSWORD_BYTES)
        String password,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, allowableValues = {"ADMIN", "EDITOR"}) @NotNull Role role) {

    public RegisterUserCommand toCommand() {
        return new RegisterUserCommand(email, fullName, password, role);
    }

    @Override
    public String toString() {
        return "RegisterRequest[email=%s, role=%s]".formatted(email, role);
    }
}
