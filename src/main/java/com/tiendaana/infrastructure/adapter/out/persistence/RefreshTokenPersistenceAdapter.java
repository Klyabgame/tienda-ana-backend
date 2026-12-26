package com.tiendaana.infrastructure.adapter.out.persistence;

import com.tiendaana.application.port.out.RefreshTokenRepositoryPort;
import com.tiendaana.domain.model.RefreshToken;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.AuthPersistenceMapper;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.RefreshTokenJpaRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RefreshTokenPersistenceAdapter implements RefreshTokenRepositoryPort {

    private final RefreshTokenJpaRepository repository;
    private final AuthPersistenceMapper mapper;

    @Override
    @Transactional
    public void save(RefreshToken token) {
        repository.saveAndFlush(mapper.toEntity(token));
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public boolean rotate(UUID currentId, RefreshToken replacement, Instant now) {
        if (repository.revokeIfActive(currentId, now) == 0) {
            return false;
        }
        repository.saveAndFlush(mapper.toEntity(replacement));
        return true;
    }

    @Override
    @Transactional
    public void revokeFamily(UUID familyId, Instant now) {
        repository.revokeFamily(familyId, now);
    }
}
