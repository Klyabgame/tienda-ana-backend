package com.tiendaana.application.port.out;

import com.tiendaana.domain.model.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepositoryPort {

    void save(RefreshToken token);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Revoca de forma atómica el token vigente {@code currentId} y guarda su reemplazo.
     *
     * @return {@code false} (sin guardar nada) si el token ya estaba revocado
     */
    boolean rotate(UUID currentId, RefreshToken replacement, Instant now);

    void revokeFamily(UUID familyId, Instant now);
}
