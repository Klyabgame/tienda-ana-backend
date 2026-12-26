package com.tiendaana.application.service;

import com.tiendaana.application.port.in.ListCategoriesUseCase;
import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.domain.model.Category;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ListCategoriesService implements ListCategoriesUseCase {

    private final CategoryRepositoryPort categories;

    @Override
    public List<Category> list() {
        return categories.findAll();
    }
}
