package com.tiendaana.application.service;

import com.tiendaana.application.command.CategoryCommand;
import com.tiendaana.application.port.in.ManageCategoriesUseCase;
import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.domain.exception.CategoryNotFoundException;
import com.tiendaana.domain.exception.ConflictException;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Slug;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ManageCategoriesService implements ManageCategoriesUseCase {

    private final CategoryRepositoryPort categories;

    @Override
    public Category create(CategoryCommand command) {
        return save(UUID.randomUUID(), command);
    }

    @Override
    public Category update(UUID id, CategoryCommand command) {
        categories.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
        return save(id, command);
    }

    @Override
    public void delete(UUID id) {
        categories.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
        if (categories.hasProducts(id)) {
            throw new ConflictException("No se puede eliminar una categoría que tiene productos");
        }
        categories.deleteById(id);
    }

    private Category save(UUID id, CategoryCommand command) {
        Category category = new Category(id, new Slug(command.slug()), command.name());
        if (categories.existsBySlugAndIdNot(command.slug(), id)) {
            throw new ConflictException("Ya existe una categoría con el slug '%s'".formatted(command.slug()));
        }
        return categories.save(category);
    }
}
