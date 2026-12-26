package com.tiendaana.infrastructure.adapter.out.persistence;

import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.domain.model.Category;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.CatalogPersistenceMapper;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.CategoryJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CategoryPersistenceAdapter implements CategoryRepositoryPort {

    private final CategoryJpaRepository repository;
    private final CatalogPersistenceMapper mapper;

    @Override
    public List<Category> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(mapper::toDomain).toList();
    }
}
