package com.tiendaana.infrastructure.adapter.out.persistence;

import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.domain.model.Category;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.CategoryEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.CatalogPersistenceMapper;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.CategoryJpaRepository;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.ProductJpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CategoryPersistenceAdapter implements CategoryRepositoryPort {

    private final CategoryJpaRepository repository;
    private final ProductJpaRepository productRepository;
    private final CatalogPersistenceMapper mapper;

    @Override
    public List<Category> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsBySlugAndIdNot(String slug, UUID id) {
        return repository.existsBySlugAndIdNot(slug, id);
    }

    @Override
    public boolean hasProducts(UUID id) {
        return productRepository.existsByCategoryId(id);
    }

    @Override
    @Transactional
    public Category save(Category category) {
        CategoryEntity entity = repository.findById(category.id()).orElseGet(() -> new CategoryEntity(category.id()));
        entity.update(category.slug().value(), category.name());
        return mapper.toDomain(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }
}
