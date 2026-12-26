package com.tiendaana.domain.model;

import java.time.Instant;
import java.util.UUID;

public record RefreshToken(
        UUID id, UUID userId, UUID familyId, String tokenHash, Instant createdAt, Instant expiresAt, Instant revokedAt) {

    public RefreshToken {
        Guard.notNull(id, "El id del refresh token");
        Guard.notNull(userId, "El usuario del refresh token");
        Guard.notNull(familyId, "La familia del refresh token");
        Guard.notNull(tokenHash, "El hash del refresh token");
        Guard.notNull(createdAt, "La fecha de creación del refresh token");
        Guard.notNull(expiresAt, "La expiración del refresh token");
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    @Override
    public String toString() {
        return "RefreshToken[id=%s, userId=%s, familyId=%s, revoked=%s]".formatted(id, userId, familyId, isRevoked());
    }
}
