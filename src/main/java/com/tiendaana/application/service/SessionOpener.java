package com.tiendaana.application.service;

import com.tiendaana.application.port.out.AccessTokenIssuerPort;
import com.tiendaana.application.port.out.RefreshTokenRepositoryPort;
import com.tiendaana.application.result.AuthSession;
import com.tiendaana.domain.model.RefreshToken;
import com.tiendaana.domain.model.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class SessionOpener {

    private static final int REFRESH_TOKEN_BYTES = 48;
    private static final String HASH_ALGORITHM = "SHA-256";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccessTokenIssuerPort accessTokens;
    private final RefreshTokenRepositoryPort refreshTokens;
    private final Clock clock;
    private final Duration refreshTokenTtl;

    AuthSession open(User user) {
        String raw = newRawToken();
        refreshTokens.save(newToken(user, UUID.randomUUID(), raw));
        return session(user, raw);
    }

    Optional<AuthSession> rotate(User user, RefreshToken current) {
        String raw = newRawToken();
        Instant now = clock.instant();
        if (!refreshTokens.rotate(current.id(), newToken(user, current.familyId(), raw), now)) {
            return Optional.empty();
        }
        return Optional.of(session(user, raw));
    }

    static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance(HASH_ALGORITHM).digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private AuthSession session(User user, String rawRefreshToken) {
        return new AuthSession(user, accessTokens.issue(user), rawRefreshToken);
    }

    private RefreshToken newToken(User user, UUID familyId, String raw) {
        Instant now = clock.instant();
        return new RefreshToken(UUID.randomUUID(), user.id(), familyId, hash(raw), now, now.plus(refreshTokenTtl), null);
    }

    private static String newRawToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
