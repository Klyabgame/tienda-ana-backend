package com.tiendaana.domain.model;

import java.util.UUID;

public record Category(UUID id, Slug slug, String name) {

    public static final int MAX_NAME_LENGTH = 80;

    public Category {
        Guard.notNull(id, "El id de la categoría");
        Guard.notNull(slug, "El slug de la categoría");
        Guard.text(name, "El nombre de la categoría", MAX_NAME_LENGTH);
    }
}
