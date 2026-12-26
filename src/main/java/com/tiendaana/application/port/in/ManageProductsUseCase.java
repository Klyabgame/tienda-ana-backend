package com.tiendaana.application.port.in;

import com.tiendaana.application.command.ProductCommand;
import com.tiendaana.domain.model.Product;
import java.util.UUID;

public interface ManageProductsUseCase {

    Product create(ProductCommand command);

    Product update(UUID id, ProductCommand command);

    void delete(UUID id);
}
