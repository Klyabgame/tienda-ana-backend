package com.tiendaana.application.port.out;

import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductSort;
import com.tiendaana.domain.model.Product;
import java.util.Optional;

public interface ProductRepositoryPort {

    PageResult<Product> search(ProductFilter filter, ProductSort sort, int page, int pageSize);

    Optional<Product> findBySlug(String slug);
}
