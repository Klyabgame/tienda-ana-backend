package com.tiendaana.application.port.in;

import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductQuery;
import com.tiendaana.domain.model.Product;

public interface ListProductsUseCase {

    PageResult<Product> list(ProductQuery query);
}
