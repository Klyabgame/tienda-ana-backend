package com.tiendaana.domain.exception;

public class ProductNotFoundException extends DomainException {

    private final String slug;

    public ProductNotFoundException(String slug) {
        super("No existe un producto con el slug '%s'".formatted(slug));
        this.slug = slug;
    }

    public String slug() {
        return slug;
    }
}
