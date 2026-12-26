package com.tiendaana.infrastructure.adapter.out.persistence;

import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductSort;
import com.tiendaana.domain.model.Product;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.CategoryEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.ProductEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.CatalogPersistenceMapper;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.CategoryJpaRepository;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.ProductJpaRepository;
import com.tiendaana.infrastructure.adapter.out.persistence.repository.ProductSpecifications;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProductPersistenceAdapter implements ProductRepositoryPort {

    private static final String FEATURED = "featured";
    private static final String NAME = "name";
    private static final String PRICE = "price";
    private static final String SLUG = "slug";

    private final ProductJpaRepository repository;
    private final CategoryJpaRepository categoryRepository;
    private final CatalogPersistenceMapper mapper;

    @Override
    public PageResult<Product> search(ProductFilter filter, ProductSort sort, int page, int pageSize) {
        PageRequest pageRequest = PageRequest.of(page - 1, pageSize, toSpringSort(sort));
        Page<Product> result = repository.findAll(ProductSpecifications.matching(filter), pageRequest)
                .map(mapper::toDomain);
        return PageResult.of(result.getContent(), result.getTotalElements(), page, pageSize);
    }

    @Override
    public Optional<Product> findBySlug(String slug) {
        return repository.findBySlug(slug).map(mapper::toDomain);
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsBySlugAndIdNot(String slug, UUID id) {
        return repository.existsBySlugAndIdNot(slug, id);
    }

    @Override
    @Transactional
    public Product save(Product product) {
        CategoryEntity category = categoryRepository.getReferenceById(product.category().id());
        ProductEntity entity = repository.findById(product.id()).orElse(null);
        if (entity == null) {
            entity = new ProductEntity(product.id(), product.createdAt());
        } else {
            mapper.removeAbsentVariants(entity, product);
            repository.flush();
        }
        mapper.apply(entity, product, category);
        return mapper.toDomain(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    private Sort toSpringSort(ProductSort sort) {
        Sort ordering = switch (sort) {
            case RELEVANCE -> Sort.by(Sort.Order.desc(FEATURED), Sort.Order.asc(NAME));
            case PRICE_ASC -> Sort.by(Sort.Order.asc(PRICE), Sort.Order.asc(NAME));
            case PRICE_DESC -> Sort.by(Sort.Order.desc(PRICE), Sort.Order.asc(NAME));
            case NAME_ASC -> Sort.by(Sort.Order.asc(NAME));
        };
        return ordering.and(Sort.by(Sort.Order.asc(SLUG)));
    }
}
