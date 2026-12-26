package com.tiendaana.application.port.out;

import com.tiendaana.domain.model.Category;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepositoryPort {

    List<Category> findAll();

    Optional<Category> findById(UUID id);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    boolean hasProducts(UUID id);

    Category save(Category category);

    void deleteById(UUID id);
}
