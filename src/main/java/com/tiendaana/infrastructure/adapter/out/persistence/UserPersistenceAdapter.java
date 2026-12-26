package com.tiendaana.infrastructure.adapter.out.persistence;

import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.domain.model.User;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.AuthPersistenceMapper;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.UserJpaRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserRepositoryPort {

    private final UserJpaRepository repository;
    private final AuthPersistenceMapper mapper;

    @Override
    public Optional<User> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(email).map(mapper::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmail(email);
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    @Transactional
    public User save(User user) {
        return mapper.toDomain(repository.saveAndFlush(mapper.toEntity(user)));
    }
}
