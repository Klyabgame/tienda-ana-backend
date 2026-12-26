package com.tiendaana.domain.model;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public record User(
        UUID id, String email, String fullName, String passwordHash, Role role, boolean enabled, Instant createdAt) {

    public static final int MAX_EMAIL_LENGTH = 254;
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MIN_PASSWORD_LENGTH = 10;
    public static final int MAX_PASSWORD_BYTES = 72;
    private static final int MAX_HASH_LENGTH = 100;
    private static final Pattern EMAIL_FORMAT = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    public User {
        Guard.notNull(id, "El id del usuario");
        email = normalizeEmail(Guard.text(email, "El correo", MAX_EMAIL_LENGTH));
        Guard.check(EMAIL_FORMAT.matcher(email).matches(), "El correo '%s' tiene un formato inválido".formatted(email));
        Guard.text(fullName, "El nombre del usuario", MAX_NAME_LENGTH);
        Guard.text(passwordHash, "El hash de la contraseña", MAX_HASH_LENGTH);
        Guard.notNull(role, "El rol del usuario");
        Guard.notNull(createdAt, "La fecha de creación del usuario");
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return "User[id=%s, email=%s, role=%s, enabled=%s]".formatted(id, email, role, enabled);
    }
}
