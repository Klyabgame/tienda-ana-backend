package com.tiendaana.domain.exception;

import java.util.UUID;

public class CategoryNotFoundException extends DomainException {

    public CategoryNotFoundException(UUID id) {
        super("No existe una categoría con el id '%s'".formatted(id));
    }
}
