package com.tiendaana.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tiendaana.application.command.RegisterUserCommand;
import com.tiendaana.application.port.out.AccessTokenIssuerPort;
import com.tiendaana.application.port.out.PasswordHasherPort;
import com.tiendaana.application.port.out.RefreshTokenRepositoryPort;
import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.application.result.AccessToken;
import com.tiendaana.application.result.AuthSession;
import com.tiendaana.application.service.GetCurrentUserService;
import com.tiendaana.application.service.LoginService;
import com.tiendaana.application.service.LogoutService;
import com.tiendaana.application.service.RefreshSessionService;
import com.tiendaana.application.service.RegisterUserService;
import com.tiendaana.domain.exception.AuthenticationFailedException;
import com.tiendaana.domain.exception.ConflictException;
import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.RefreshToken;
import com.tiendaana.domain.model.Role;
import com.tiendaana.domain.model.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServicesTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final Duration REFRESH_TTL = Duration.ofDays(7);
    private static final String PASSWORD = "una-clave-larga-1";
    private static final String HASH = "$hash";

    @Mock
    private UserRepositoryPort users;

    @Mock
    private RefreshTokenRepositoryPort refreshTokens;

    @Mock
    private PasswordHasherPort hasher;

    @Mock
    private AccessTokenIssuerPort accessTokens;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final User ana = new User(UUID.randomUUID(), "ana@boutiqueana.com.pe", "Ana", HASH, Role.ADMIN, true, NOW);

    @BeforeEach
    void stubCommon() {
        org.mockito.Mockito.lenient().when(hasher.hash(anyString())).thenReturn("$dummy");
        org.mockito.Mockito.lenient().when(accessTokens.issue(any()))
                .thenReturn(new AccessToken("jwt", NOW.plusSeconds(900)));
    }

    private LoginService login() {
        return new LoginService(users, hasher, accessTokens, refreshTokens, clock, REFRESH_TTL);
    }

    private RefreshSessionService refresh() {
        return new RefreshSessionService(users, refreshTokens, accessTokens, clock, REFRESH_TTL);
    }

    private RefreshToken storedToken(Instant revokedAt, Instant expiresAt) {
        return new RefreshToken(UUID.randomUUID(), ana.id(), UUID.randomUUID(), "hash", NOW.minusSeconds(60), expiresAt,
                revokedAt);
    }

    @Test
    void loginIssuesTokensAndStoresOnlyTheRefreshTokenHash() {
        when(users.findByEmail("ana@boutiqueana.com.pe")).thenReturn(Optional.of(ana));
        when(hasher.matches(PASSWORD, HASH)).thenReturn(true);

        AuthSession session = login().login("  ANA@boutiqueana.com.pe ", PASSWORD);

        assertThat(session.user()).isEqualTo(ana);
        assertThat(session.accessToken().value()).isEqualTo("jwt");
        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokens).save(saved.capture());
        assertThat(saved.getValue().tokenHash()).hasSize(64).isNotEqualTo(session.refreshToken());
        assertThat(saved.getValue().expiresAt()).isEqualTo(NOW.plus(REFRESH_TTL));
        assertThat(saved.getValue().isRevoked()).isFalse();
        assertThat(session.refreshToken()).hasSizeGreaterThanOrEqualTo(64);
        assertThat(session.toString()).doesNotContain(session.refreshToken());
    }

    @Test
    void loginFailsWithTheSameMessageForUnknownEmailWrongPasswordAndDisabledUsers() {
        User disabled = new User(UUID.randomUUID(), "off@b.co", "Off", HASH, Role.EDITOR, false, NOW);
        when(users.findByEmail("nadie@b.co")).thenReturn(Optional.empty());
        when(users.findByEmail("ana@boutiqueana.com.pe")).thenReturn(Optional.of(ana));
        when(users.findByEmail("off@b.co")).thenReturn(Optional.of(disabled));
        when(hasher.matches(eq(PASSWORD), eq(HASH))).thenReturn(false, true);
        when(hasher.matches(PASSWORD, "$dummy")).thenReturn(false);

        LoginService service = login();
        assertThatThrownBy(() -> service.login("nadie@b.co", PASSWORD))
                .isInstanceOf(AuthenticationFailedException.class).hasMessage("Credenciales inválidas");
        assertThatThrownBy(() -> service.login("ana@boutiqueana.com.pe", PASSWORD))
                .isInstanceOf(AuthenticationFailedException.class).hasMessage("Credenciales inválidas");
        assertThatThrownBy(() -> service.login("off@b.co", PASSWORD))
                .isInstanceOf(AuthenticationFailedException.class).hasMessage("Credenciales inválidas");
        verify(hasher).matches(PASSWORD, "$dummy");
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void refreshRotatesTheTokenKeepingTheFamily() {
        RefreshToken current = storedToken(null, NOW.plusSeconds(3600));
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.of(current));
        when(users.findById(ana.id())).thenReturn(Optional.of(ana));
        when(refreshTokens.rotate(eq(current.id()), any(), eq(NOW))).thenReturn(true);

        AuthSession session = refresh().refresh("raw-token");

        ArgumentCaptor<RefreshToken> replacement = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokens).rotate(eq(current.id()), replacement.capture(), eq(NOW));
        assertThat(replacement.getValue().familyId()).isEqualTo(current.familyId());
        assertThat(replacement.getValue().id()).isNotEqualTo(current.id());
        assertThat(session.refreshToken()).isNotEqualTo("raw-token");
    }

    @Test
    void refreshRejectsUnknownAndExpiredTokens() {
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> refresh().refresh("desconocido")).isInstanceOf(AuthenticationFailedException.class);

        when(refreshTokens.findByTokenHash(anyString()))
                .thenReturn(Optional.of(storedToken(null, NOW.minusSeconds(1))));
        assertThatThrownBy(() -> refresh().refresh("expirado")).isInstanceOf(AuthenticationFailedException.class);
        verify(refreshTokens, never()).revokeFamily(any(), any());
    }

    @Test
    void reusingARevokedTokenRevokesTheWholeFamily() {
        RefreshToken reused = storedToken(NOW.minusSeconds(10), NOW.plusSeconds(3600));
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.of(reused));

        assertThatThrownBy(() -> refresh().refresh("ya-usado")).isInstanceOf(AuthenticationFailedException.class);

        verify(refreshTokens).revokeFamily(reused.familyId(), NOW);
        verify(refreshTokens, never()).rotate(any(), any(), any());
    }

    @Test
    void losingTheRotationRaceRevokesTheFamily() {
        RefreshToken current = storedToken(null, NOW.plusSeconds(3600));
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.of(current));
        when(users.findById(ana.id())).thenReturn(Optional.of(ana));
        when(refreshTokens.rotate(any(), any(), any())).thenReturn(false);

        assertThatThrownBy(() -> refresh().refresh("carrera")).isInstanceOf(AuthenticationFailedException.class);

        verify(refreshTokens).revokeFamily(current.familyId(), NOW);
    }

    @Test
    void refreshRejectsDisabledOrMissingUsers() {
        RefreshToken current = storedToken(null, NOW.plusSeconds(3600));
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.of(current));
        User disabled = new User(ana.id(), ana.email(), "Ana", HASH, Role.ADMIN, false, NOW);
        when(users.findById(ana.id())).thenReturn(Optional.of(disabled), Optional.empty());

        assertThatThrownBy(() -> refresh().refresh("a")).isInstanceOf(AuthenticationFailedException.class);
        assertThatThrownBy(() -> refresh().refresh("a")).isInstanceOf(AuthenticationFailedException.class);
        verify(refreshTokens, never()).rotate(any(), any(), any());
    }

    @Test
    void logoutRevokesTheFamilyAndIgnoresUnknownTokens() {
        RefreshToken current = storedToken(null, NOW.plusSeconds(3600));
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.of(current), Optional.empty());
        LogoutService service = new LogoutService(refreshTokens, clock);

        service.logout("conocido");
        service.logout("desconocido");

        verify(refreshTokens).revokeFamily(current.familyId(), NOW);
        verify(refreshTokens, org.mockito.Mockito.times(1)).revokeFamily(any(), any());
    }

    @Test
    void registerHashesThePasswordAndNormalizesTheEmail() {
        when(users.existsByEmail("nuevo@b.co")).thenReturn(false);
        when(hasher.hash(PASSWORD)).thenReturn("$new-hash");
        when(users.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        User created = new RegisterUserService(users, hasher, clock)
                .register(new RegisterUserCommand(" Nuevo@B.co ", "Nuevo", PASSWORD, Role.EDITOR));

        assertThat(created.email()).isEqualTo("nuevo@b.co");
        assertThat(created.passwordHash()).isEqualTo("$new-hash");
        assertThat(created.role()).isEqualTo(Role.EDITOR);
        assertThat(created.enabled()).isTrue();
        assertThat(created.createdAt()).isEqualTo(NOW);
    }

    @Test
    void registerRejectsDuplicatedEmailsAndWeakOrOversizedPasswords() {
        when(users.existsByEmail("ana@boutiqueana.com.pe")).thenReturn(true);
        RegisterUserService service = new RegisterUserService(users, hasher, clock);

        assertThatThrownBy(() -> service.register(
                new RegisterUserCommand("ana@boutiqueana.com.pe", "Ana", PASSWORD, Role.ADMIN)))
                .isInstanceOf(ConflictException.class);
        for (String password : new String[] {null, "corta", "ñ".repeat(37)}) {
            assertThatThrownBy(() -> service.register(new RegisterUserCommand("x@b.co", "X", password, Role.ADMIN)))
                    .as(String.valueOf(password)).isInstanceOf(InvalidDomainValueException.class);
        }
        verify(users, never()).save(any());
    }

    @Test
    void currentUserMustExistAndBeEnabled() {
        User disabled = new User(UUID.randomUUID(), "off@b.co", "Off", HASH, Role.EDITOR, false, NOW);
        when(users.findById(ana.id())).thenReturn(Optional.of(ana));
        when(users.findById(disabled.id())).thenReturn(Optional.of(disabled));
        when(users.findById(UUID.fromString("00000000-0000-0000-0000-000000000000"))).thenReturn(Optional.empty());
        GetCurrentUserService service = new GetCurrentUserService(users);

        assertThat(service.getById(ana.id())).isEqualTo(ana);
        assertThatThrownBy(() -> service.getById(disabled.id())).isInstanceOf(AuthenticationFailedException.class);
        assertThatThrownBy(() -> service.getById(new UUID(0, 0))).isInstanceOf(AuthenticationFailedException.class);
    }
}
