package com.tiendaana.application.port.in;

import com.tiendaana.application.command.CategoryCommand;
import com.tiendaana.domain.model.Category;
import java.util.UUID;

public interface ManageCategoriesUseCase {

    Category create(CategoryCommand command);

    Category update(UUID id, CategoryCommand command);

    void delete(UUID id);
}
