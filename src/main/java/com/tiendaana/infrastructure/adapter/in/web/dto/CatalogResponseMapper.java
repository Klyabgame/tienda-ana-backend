package com.tiendaana.infrastructure.adapter.in.web.dto;

import com.tiendaana.application.query.PageResult;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.infrastructure.config.StorageProperties;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CatalogResponseMapper {

    private final StorageProperties storage;

    public ProductPageResponse toResponse(PageResult<Product> page) {
        return new ProductPageResponse(
                toResponse(page.items()), page.total(), page.page(), page.pageSize(), page.totalPages());
    }

    public List<ProductResponse> toResponse(List<Product> products) {
        return products.stream().map(this::toResponse).toList();
    }

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.id().toString(),
                product.slug().value(),
                product.name(),
                product.description(),
                product.price().amount(),
                toResponse(product.category()),
                product.images().stream().map(this::toUrl).toList(),
                product.variants().stream().map(this::toResponse).toList(),
                product.stock(),
                product.featured(),
                DateTimeFormatter.ISO_INSTANT.format(product.createdAt()));
    }

    public List<CategoryResponse> toCategoryResponses(List<Category> categories) {
        return categories.stream().map(this::toResponse).toList();
    }

    public CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.id().toString(), category.slug().value(), category.name());
    }

    private String toUrl(ProductImage image) {
        return image.fileId() == null ? image.path() : storage.publicUrl(image.fileId());
    }

    private VariantResponse toResponse(Variant variant) {
        Money priceDelta = variant.priceDelta();
        return new VariantResponse(
                variant.id().toString(),
                variant.kind().name().toLowerCase(Locale.ROOT),
                variant.label(),
                variant.stock(),
                variant.colorHex(),
                priceDelta == null ? null : priceDelta.amount());
    }
}
