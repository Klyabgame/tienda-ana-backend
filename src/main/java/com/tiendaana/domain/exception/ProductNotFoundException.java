package com.tiendaana.domain.exception;

import java.util.UUID;

public class ProductNotFoundException extends DomainException {

    private final String slug;

    public ProductNotFoundException(String slug) {
        super("No existe un producto con el slug '%s'".formatted(slug));
        this.slug = slug;
    }

    private ProductNotFoundException(UUID id) {
        super("No existe un producto con el id '%s'".formatted(id));
        this.slug = null;
    }

    public static ProductNotFoundException withId(UUID id) {
        return new ProductNotFoundException(id);
    }

    public String slug() {
        return slug;
    }
}
