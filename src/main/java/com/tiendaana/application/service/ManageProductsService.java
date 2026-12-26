package com.tiendaana.application.service;

import com.tiendaana.application.command.ProductCommand;
import com.tiendaana.application.command.VariantCommand;
import com.tiendaana.application.port.in.ManageProductsUseCase;
import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.application.port.out.ImageUrlResolverPort;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.domain.exception.ConflictException;
import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.exception.ProductNotFoundException;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Slug;
import com.tiendaana.domain.model.Variant;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ManageProductsService implements ManageProductsUseCase {

    private final ProductRepositoryPort products;
    private final CategoryRepositoryPort categories;
    private final ImageUrlResolverPort imageUrls;
    private final Clock clock;

    @Override
    public Product create(ProductCommand command) {
        return save(UUID.randomUUID(), command, clock.instant(), Set.of());
    }

    @Override
    public Product update(UUID id, ProductCommand command) {
        Product current = products.findById(id).orElseThrow(() -> ProductNotFoundException.withId(id));
        Set<UUID> currentVariantIds = current.variants().stream().map(Variant::id).collect(Collectors.toSet());
        return save(id, command, current.createdAt(), currentVariantIds);
    }

    @Override
    public void delete(UUID id) {
        products.findById(id).orElseThrow(() -> ProductNotFoundException.withId(id));
        products.deleteById(id);
    }

    private Product save(UUID id, ProductCommand command, Instant createdAt, Set<UUID> reusableVariantIds) {
        Category category = categories.findById(command.categoryId()).orElseThrow(() ->
                new InvalidDomainValueException("No existe la categoría con id '%s'".formatted(command.categoryId())));
        Product product = new Product(
                id,
                new Slug(command.slug()),
                command.name(),
                command.description(),
                new Money(command.price()),
                category,
                command.images().stream().map(this::toImage).toList(),
                command.variants().stream().map(variant -> toVariant(variant, reusableVariantIds)).toList(),
                command.featured(),
                createdAt);
        if (products.existsBySlugAndIdNot(command.slug(), id)) {
            throw new ConflictException("Ya existe un producto con el slug '%s'".formatted(command.slug()));
        }
        return products.save(product);
    }

    private ProductImage toImage(String reference) {
        return imageUrls.fileIdOf(reference).map(ProductImage::ofStoredFile).orElseGet(() -> ProductImage.ofPath(reference));
    }

    private static Variant toVariant(VariantCommand command, Set<UUID> reusableIds) {
        UUID id = command.id() != null && reusableIds.contains(command.id()) ? command.id() : UUID.randomUUID();
        Money priceDelta = command.priceDelta() == null ? null : new Money(command.priceDelta());
        return new Variant(id, command.kind(), command.label(), command.stock(), command.colorHex(), priceDelta);
    }
}
