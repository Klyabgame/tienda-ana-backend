package com.tiendaana.application.service;

import com.tiendaana.application.port.in.RefreshSessionUseCase;
import com.tiendaana.application.port.out.AccessTokenIssuerPort;
import com.tiendaana.application.port.out.RefreshTokenRepositoryPort;
import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.application.result.AuthSession;
import com.tiendaana.domain.exception.AuthenticationFailedException;
import com.tiendaana.domain.model.RefreshToken;
import com.tiendaana.domain.model.User;
import java.time.Clock;
import java.time.Duration;

public class RefreshSessionService implements RefreshSessionUseCase {

    static final String INVALID_REFRESH_TOKEN = "Refresh token inválido o expirado";

    private final UserRepositoryPort users;
    private final RefreshTokenRepositoryPort refreshTokens;
    private final SessionOpener sessions;
    private final Clock clock;

    public RefreshSessionService(
            UserRepositoryPort users,
            RefreshTokenRepositoryPort refreshTokens,
            AccessTokenIssuerPort accessTokens,
            Clock clock,
            Duration refreshTokenTtl) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.sessions = new SessionOpener(accessTokens, refreshTokens, clock, refreshTokenTtl);
        this.clock = clock;
    }

    @Override
    public AuthSession refresh(String rawRefreshToken) {
        RefreshToken current = refreshTokens.findByTokenHash(SessionOpener.hash(rawRefreshToken))
                .orElseThrow(RefreshSessionService::invalid);
        if (current.isRevoked()) {
            // Un token ya rotado que reaparece indica robo: se invalida toda la familia
            refreshTokens.revokeFamily(current.familyId(), clock.instant());
            throw invalid();
        }
        if (current.isExpired(clock.instant())) {
            throw invalid();
        }
        User user = users.findById(current.userId()).filter(User::enabled).orElseThrow(RefreshSessionService::invalid);
        return sessions.rotate(user, current).orElseGet(() -> {
            refreshTokens.revokeFamily(current.familyId(), clock.instant());
            throw invalid();
        });
    }

    private static AuthenticationFailedException invalid() {
        return new AuthenticationFailedException(INVALID_REFRESH_TOKEN);
    }
}
