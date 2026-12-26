package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.application.port.in.GetCurrentUserUseCase;
import com.tiendaana.application.port.in.LoginUseCase;
import com.tiendaana.application.port.in.LogoutUseCase;
import com.tiendaana.application.port.in.RefreshSessionUseCase;
import com.tiendaana.application.port.in.RegisterUserUseCase;
import com.tiendaana.infrastructure.adapter.in.web.dto.AuthResponse;
import com.tiendaana.infrastructure.adapter.in.web.dto.AuthResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.dto.LoginRequest;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProblemDetailResponse;
import com.tiendaana.infrastructure.adapter.in.web.dto.RefreshRequest;
import com.tiendaana.infrastructure.adapter.in.web.dto.RegisterRequest;
import com.tiendaana.infrastructure.adapter.in.web.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(CatalogApi.BASE_PATH + "/auth")
@Tag(name = "Autenticación", description = "Login, renovación de sesión con refresh token y registro de usuarios")
@RequiredArgsConstructor
public class AuthController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final LoginUseCase loginUseCase;
    private final RefreshSessionUseCase refreshSession;
    private final LogoutUseCase logoutUseCase;
    private final RegisterUserUseCase registerUser;
    private final GetCurrentUserUseCase getCurrentUser;
    private final AuthResponseMapper mapper;

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión",
            description = "Devuelve un access token JWT (corta vida) y un refresh token de un solo uso.")
    @ApiResponse(responseCode = "200", description = "Sesión iniciada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Credenciales inválidas",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return mapper.toResponse(loginUseCase.login(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar la sesión",
            description = "Canjea un refresh token por un nuevo par de tokens. El refresh token enviado queda "
                    + "invalidado; reutilizarlo revoca toda la sesión.")
    @ApiResponse(responseCode = "200", description = "Nuevo par de tokens")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Refresh token inválido, expirado o reutilizado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return mapper.toResponse(refreshSession.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cerrar sesión",
            description = "Revoca la sesión del refresh token indicado. Es idempotente: un token desconocido también "
                    + "responde 204. El access token sigue siendo válido hasta que expire.")
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public void logout(@Valid @RequestBody RefreshRequest request) {
        logoutUseCase.logout(request.refreshToken());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Registrar un usuario",
            description = "Solo un ADMIN puede crear usuarios nuevos (ADMIN o EDITOR). No hay registro público.")
    @ApiResponse(responseCode = "201", description = "Usuario creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "409", description = "El correo ya está registrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return mapper.toResponse(registerUser.register(request.toCommand()));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Usuario autenticado", description = "Devuelve el usuario dueño del access token.")
    @ApiResponse(responseCode = "200", description = "Usuario actual")
    @ApiResponse(responseCode = "401", description = "Sin access token válido o usuario deshabilitado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return mapper.toResponse(getCurrentUser.getById(UUID.fromString(jwt.getSubject())));
    }
}
