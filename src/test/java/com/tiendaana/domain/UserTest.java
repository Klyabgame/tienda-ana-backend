package com.tiendaana.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.RefreshToken;
import com.tiendaana.domain.model.Role;
import com.tiendaana.domain.model.User;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static User user(String email) {
        return new User(UUID.randomUUID(), email, "Ana Gómez", "$2a$12$hash", Role.EDITOR, true, NOW);
    }

    @Test
    void normalizesEmailToLowerCaseWithoutSurroundingSpaces() {
        assertThat(user("  Ana@BoutiqueAna.com.PE ").email()).isEqualTo("ana@boutiqueana.com.pe");
    }

    @Test
    void rejectsMalformedEmails() {
        for (String email : new String[] {"sin-arroba", "a@b", "a b@c.com", "@c.com", " "}) {
            assertThatThrownBy(() -> user(email)).as(email).isInstanceOf(InvalidDomainValueException.class);
        }
    }

    @Test
    void rejectsMissingRoleAndHash() {
        assertThatThrownBy(() -> new User(UUID.randomUUID(), "a@b.co", "Ana", "h", null, true, NOW))
                .isInstanceOf(InvalidDomainValueException.class);
        assertThatThrownBy(() -> new User(UUID.randomUUID(), "a@b.co", "Ana", " ", Role.ADMIN, true, NOW))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void toStringNeverExposesThePasswordHash() {
        assertThat(user("a@b.co").toString()).doesNotContain("$2a$12$hash").contains("a@b.co");
    }

    @Test
    void refreshTokenKnowsWhenItIsRevokedOrExpired() {
        RefreshToken active = new RefreshToken(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "h", NOW, NOW.plusSeconds(60), null);
        RefreshToken revoked = new RefreshToken(
                active.id(), active.userId(), active.familyId(), "h", NOW, NOW.plusSeconds(60), NOW);

        assertThat(active.isRevoked()).isFalse();
        assertThat(revoked.isRevoked()).isTrue();
        assertThat(active.isExpired(NOW.plusSeconds(59))).isFalse();
        assertThat(active.isExpired(NOW.plusSeconds(60))).isTrue();
        assertThat(active.toString()).doesNotContain("h]").contains("revoked=false");
    }

    @Test
    void refreshTokenRequiresItsFields() {
        assertThatThrownBy(() -> new RefreshToken(null, UUID.randomUUID(), UUID.randomUUID(), "h", NOW, NOW, null))
                .isInstanceOf(InvalidDomainValueException.class);
    }
}
