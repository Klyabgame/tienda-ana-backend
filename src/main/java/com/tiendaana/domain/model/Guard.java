package com.tiendaana.domain.model;

import com.tiendaana.domain.exception.InvalidDomainValueException;

final class Guard {

    private Guard() {
    }

    static <T> T notNull(T value, String field) {
        if (value == null) {
            throw new InvalidDomainValueException("%s es obligatorio".formatted(field));
        }
        return value;
    }

    static String text(String value, String field, int maxLength) {
        notNull(value, field);
        if (value.isBlank() || value.length() > maxLength) {
            throw new InvalidDomainValueException(
                    "%s debe tener entre 1 y %d caracteres".formatted(field, maxLength));
        }
        return value;
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new InvalidDomainValueException(message);
        }
    }
}
