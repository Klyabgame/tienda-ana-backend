package com.tiendaana.application.service;

import com.tiendaana.application.command.RegisterUserCommand;
import com.tiendaana.application.port.in.RegisterUserUseCase;
import com.tiendaana.application.port.out.PasswordHasherPort;
import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.domain.exception.ConflictException;
import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.User;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RegisterUserService implements RegisterUserUseCase {

    private final UserRepositoryPort users;
    private final PasswordHasherPort passwordHasher;
    private final Clock clock;

    @Override
    public User register(RegisterUserCommand command) {
        validatePassword(command.password());
        String email = User.normalizeEmail(command.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("Ya existe un usuario con el correo '%s'".formatted(email));
        }
        User user = new User(UUID.randomUUID(), email, command.fullName(), passwordHasher.hash(command.password()),
                command.role(), true, clock.instant());
        return users.save(user);
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < User.MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > User.MAX_PASSWORD_BYTES) {
            throw new InvalidDomainValueException(
                    "La contraseña debe tener entre %d y %d caracteres".formatted(User.MIN_PASSWORD_LENGTH, User.MAX_PASSWORD_BYTES));
        }
    }
}
