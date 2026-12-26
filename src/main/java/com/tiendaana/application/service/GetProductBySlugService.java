package com.tiendaana.application.service;

import com.tiendaana.application.port.in.GetProductBySlugUseCase;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.domain.exception.ProductNotFoundException;
import com.tiendaana.domain.model.Product;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductBySlugService implements GetProductBySlugUseCase {

    private final ProductRepositoryPort products;

    @Override
    public Product getBySlug(String slug) {
        return products.findBySlug(slug).orElseThrow(() -> new ProductNotFoundException(slug));
    }
}
