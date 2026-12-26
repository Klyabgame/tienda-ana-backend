package com.tiendaana.infrastructure.adapter.out.persistence.mapper;

import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.Slug;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.CategoryEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.ProductEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.VariantEntity;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CatalogPersistenceMapper {

    public Category toDomain(CategoryEntity entity) {
        return new Category(entity.getId(), new Slug(entity.getSlug()), entity.getName());
    }

    public Product toDomain(ProductEntity entity) {
        return new Product(
                entity.getId(),
                new Slug(entity.getSlug()),
                entity.getName(),
                entity.getDescription(),
                new Money(entity.getPrice()),
                toDomain(entity.getCategory()),
                List.copyOf(entity.getImages()),
                entity.getVariants().stream().map(this::toDomain).toList(),
                entity.isFeatured(),
                entity.getCreatedAt());
    }

    private Variant toDomain(VariantEntity entity) {
        Money priceDelta = entity.getPriceDelta() == null ? null : new Money(entity.getPriceDelta());
        return new Variant(
                entity.getId(),
                entity.getKind(),
                entity.getLabel(),
                entity.getStock(),
                entity.getColorHex(),
                priceDelta);
    }
}
