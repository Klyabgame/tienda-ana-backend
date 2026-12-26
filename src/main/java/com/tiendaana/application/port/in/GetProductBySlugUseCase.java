package com.tiendaana.application.port.in;

import com.tiendaana.domain.model.Product;

public interface GetProductBySlugUseCase {

    Product getBySlug(String slug);
}
