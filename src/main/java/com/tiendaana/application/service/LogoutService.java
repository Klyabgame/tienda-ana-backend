package com.tiendaana.application.service;

import com.tiendaana.application.port.in.LogoutUseCase;
import com.tiendaana.application.port.out.RefreshTokenRepositoryPort;
import java.time.Clock;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class LogoutService implements LogoutUseCase {

    private final RefreshTokenRepositoryPort refreshTokens;
    private final Clock clock;

    @Override
    public void logout(String rawRefreshToken) {
        refreshTokens.findByTokenHash(SessionOpener.hash(rawRefreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.familyId(), clock.instant()));
    }
}
