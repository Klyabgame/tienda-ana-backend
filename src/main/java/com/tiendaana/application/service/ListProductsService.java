package com.tiendaana.application.service;

import com.tiendaana.application.port.in.ListProductsUseCase;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductQuery;
import com.tiendaana.domain.model.Product;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ListProductsService implements ListProductsUseCase {

    private final ProductRepositoryPort products;

    @Override
    public PageResult<Product> list(ProductQuery query) {
        ProductFilter filter = ProductFilter.of(query.search(), query.categorySlug());
        PageResult<Product> result = products.search(filter, query.sort(), query.page(), query.pageSize());
        if (result.isBeyondLastPage()) {
            return products.search(filter, query.sort(), result.totalPages(), query.pageSize());
        }
        return result;
    }
}
