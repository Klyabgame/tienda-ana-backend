package com.tiendaana.support;

import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Slug;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.domain.model.VariantKind;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Fixtures {

    private Fixtures() {
    }

    public static Category category(String slug) {
        return new Category(UUID.nameUUIDFromBytes(slug.getBytes()), new Slug(slug), slug.toUpperCase());
    }

    public static Variant variant(String label, int stock) {
        return new Variant(UUID.nameUUIDFromBytes(label.getBytes()), VariantKind.SIZE, label, stock, null, null);
    }

    public static Product product(String slug, String categorySlug, Variant... variants) {
        return new Product(
                UUID.nameUUIDFromBytes(slug.getBytes()),
                new Slug(slug),
                slug.replace('-', ' '),
                "Descripción de " + slug,
                Money.of("10"),
                category(categorySlug),
                List.of(ProductImage.ofPath("/images/products/" + slug + "-1.svg")),
                List.of(variants),
                false,
                Instant.parse("2026-01-01T00:00:00Z"));
    }
}
