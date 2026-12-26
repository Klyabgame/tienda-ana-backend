package com.tiendaana.infrastructure.adapter.out.persistence.repository;

import com.tiendaana.infrastructure.adapter.out.persistence.entity.CategoryEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryJpaRepository extends JpaRepository<CategoryEntity, UUID> {

    List<CategoryEntity> findAllByOrderByNameAsc();

    boolean existsBySlugAndIdNot(String slug, UUID id);
}
