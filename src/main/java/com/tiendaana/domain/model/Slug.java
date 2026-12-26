package com.tiendaana.domain.model;

import java.util.regex.Pattern;

public record Slug(String value) {

    public static final int MAX_LENGTH = 120;
    private static final Pattern FORMAT = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    public Slug {
        Guard.text(value, "El slug", MAX_LENGTH);
        Guard.check(FORMAT.matcher(value).matches(), "El slug '%s' tiene un formato inválido".formatted(value));
    }

    @Override
    public String toString() {
        return value;
    }
}
