package com.tiendaana.application.service;

import com.tiendaana.application.port.in.GetRelatedProductsUseCase;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductQuery;
import com.tiendaana.application.query.ProductSort;
import com.tiendaana.domain.model.Product;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetRelatedProductsService implements GetRelatedProductsUseCase {

    private final ProductRepositoryPort products;

    @Override
    public List<Product> getRelated(String slug, int limit) {
        int effectiveLimit = Math.clamp(limit, ProductQuery.MIN_PAGE_SIZE, ProductQuery.MAX_PAGE_SIZE);
        return products.findBySlug(slug)
                .map(product -> findSameCategory(product, effectiveLimit))
                .orElseGet(List::of);
    }

    private List<Product> findSameCategory(Product product, int limit) {
        ProductFilter filter = ProductFilter.relatedTo(product.category().slug().value(), product.slug().value());
        return products.search(filter, ProductSort.RELEVANCE, ProductQuery.FIRST_PAGE, limit).items();
    }
}
