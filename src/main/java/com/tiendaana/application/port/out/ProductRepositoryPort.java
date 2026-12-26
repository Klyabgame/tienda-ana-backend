package com.tiendaana.application.port.out;

import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductSort;
import com.tiendaana.domain.model.Product;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {

    PageResult<Product> search(ProductFilter filter, ProductSort sort, int page, int pageSize);

    Optional<Product> findBySlug(String slug);

    Optional<Product> findById(UUID id);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    Product save(Product product);

    void deleteById(UUID id);
}
