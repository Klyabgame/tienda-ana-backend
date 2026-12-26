package com.tiendaana.infrastructure.adapter.out.persistence.mapper;

import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Slug;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.CategoryEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.ProductEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.ProductImageValue;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.VariantEntity;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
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
                entity.getImages().stream().map(image -> new ProductImage(image.getUrl(), image.getFileId())).toList(),
                entity.getVariants().stream()
                        .sorted(Comparator.comparingInt(VariantEntity::getPosition))
                        .map(this::toDomain)
                        .toList(),
                entity.isFeatured(),
                entity.getCreatedAt());
    }

    public void removeAbsentVariants(ProductEntity entity, Product product) {
        Set<UUID> keptIds = product.variants().stream().map(Variant::id).collect(Collectors.toSet());
        entity.getVariants().removeIf(variant -> !keptIds.contains(variant.getId()));
    }

    public void apply(ProductEntity entity, Product product, CategoryEntity category) {
        entity.update(
                product.slug().value(),
                product.name(),
                product.description(),
                product.price().amount(),
                category,
                product.featured());
        entity.getImages().clear();
        product.images().forEach(image -> entity.getImages().add(new ProductImageValue(image.path(), image.fileId())));
        Map<UUID, VariantEntity> existing = entity.getVariants().stream()
                .collect(Collectors.toMap(VariantEntity::getId, Function.identity()));
        for (int position = 0; position < product.variants().size(); position++) {
            Variant variant = product.variants().get(position);
            VariantEntity target = existing.get(variant.id());
            if (target == null) {
                target = new VariantEntity(variant.id(), entity);
                entity.getVariants().add(target);
            }
            target.update(
                    variant.kind(),
                    variant.label(),
                    variant.stock(),
                    variant.colorHex(),
                    variant.priceDelta() == null ? null : variant.priceDelta().amount(),
                    position);
        }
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
