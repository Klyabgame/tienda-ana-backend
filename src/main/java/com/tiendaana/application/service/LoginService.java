package com.tiendaana.application.service;

import com.tiendaana.application.port.in.LoginUseCase;
import com.tiendaana.application.port.out.AccessTokenIssuerPort;
import com.tiendaana.application.port.out.PasswordHasherPort;
import com.tiendaana.application.port.out.RefreshTokenRepositoryPort;
import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.application.result.AuthSession;
import com.tiendaana.domain.exception.AuthenticationFailedException;
import com.tiendaana.domain.model.User;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

public class LoginService implements LoginUseCase {

    static final String INVALID_CREDENTIALS = "Credenciales inválidas";

    private final UserRepositoryPort users;
    private final PasswordHasherPort passwordHasher;
    private final SessionOpener sessions;
    private final String unknownUserHash;

    public LoginService(
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher,
            AccessTokenIssuerPort accessTokens,
            RefreshTokenRepositoryPort refreshTokens,
            Clock clock,
            Duration refreshTokenTtl) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.sessions = new SessionOpener(accessTokens, refreshTokens, clock, refreshTokenTtl);
        this.unknownUserHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    @Override
    public AuthSession login(String email, String password) {
        Optional<User> user = users.findByEmail(User.normalizeEmail(email));
        // Se compara siempre contra un hash para que el tiempo de respuesta no revele si el correo existe
        boolean passwordMatches = passwordHasher.matches(password, user.map(User::passwordHash).orElse(unknownUserHash));
        if (user.isEmpty() || !passwordMatches || !user.get().enabled()) {
            throw new AuthenticationFailedException(INVALID_CREDENTIALS);
        }
        return sessions.open(user.get());
    }
}
