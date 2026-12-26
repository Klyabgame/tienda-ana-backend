package com.tiendaana.infrastructure.adapter.out.persistence.repository;

import com.tiendaana.infrastructure.adapter.out.persistence.entity.ProductEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID>, JpaSpecificationExecutor<ProductEntity> {

    String CATEGORY = "category";

    @EntityGraph(attributePaths = CATEGORY)
    Optional<ProductEntity> findBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    boolean existsByCategoryId(UUID categoryId);

    @Override
    @EntityGraph(attributePaths = CATEGORY)
    Page<ProductEntity> findAll(Specification<ProductEntity> specification, Pageable pageable);
}
