package com.tiendaana.application.port.out;

import com.tiendaana.domain.model.User;
import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long count();

    User save(User user);
}
