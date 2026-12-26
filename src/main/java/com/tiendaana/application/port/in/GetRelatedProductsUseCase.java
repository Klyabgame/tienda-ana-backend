package com.tiendaana.application.port.in;

import com.tiendaana.domain.model.Product;
import java.util.List;

public interface GetRelatedProductsUseCase {

    List<Product> getRelated(String slug, int limit);
}
