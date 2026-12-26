package com.tiendaana.infrastructure.adapter.in.web.dto;

import com.tiendaana.application.result.AuthSession;
import com.tiendaana.domain.model.User;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class AuthResponseMapper {

    private static final String BEARER = "Bearer";

    public AuthResponse toResponse(AuthSession session) {
        return new AuthResponse(
                BEARER,
                session.accessToken().value(),
                DateTimeFormatter.ISO_INSTANT.format(session.accessToken().expiresAt()),
                session.refreshToken(),
                toResponse(session.user()));
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.id().toString(),
                user.email(),
                user.fullName(),
                user.role().name(),
                DateTimeFormatter.ISO_INSTANT.format(user.createdAt()));
    }
}
