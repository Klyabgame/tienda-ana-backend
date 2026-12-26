package com.tiendaana.domain;

import static com.tiendaana.support.Fixtures.product;
import static com.tiendaana.support.Fixtures.variant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Slug;
import com.tiendaana.support.Fixtures;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductTest {

    @Test
    void stockIsTheSumOfVariantStock() {
        Product product = product("vestido", "ropa", variant("S", 2), variant("M", 3), variant("L", 0));

        assertThat(product.stock()).isEqualTo(5);
    }

    @Test
    void stockIsZeroWithoutVariants() {
        assertThat(product("sin-variantes", "ropa").stock()).isZero();
    }

    @Test
    void collectionsAreImmutableCopies() {
        List<ProductImage> images = new ArrayList<>(List.of(ProductImage.ofPath("/a.svg")));
        Product product = new Product(UUID.randomUUID(), new Slug("p"), "P", "d", Money.of("1"),
                Fixtures.category("ropa"), images, List.of(), false, Instant.EPOCH);
        images.add(ProductImage.ofPath("/b.svg"));

        assertThat(product.images()).containsExactly(ProductImage.ofPath("/a.svg"));
        assertThatThrownBy(() -> product.images().add(ProductImage.ofPath("/c.svg"))).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> product.variants().add(variant("S", 1)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsNegativePrice() {
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), new Slug("p"), "P", "d", Money.of("-1"),
                Fixtures.category("ropa"), List.of(), List.of(), false, Instant.EPOCH))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsBlankNameAndMissingCategory() {
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), new Slug("p"), " ", "d", Money.of("1"),
                Fixtures.category("ropa"), List.of(), List.of(), false, Instant.EPOCH))
                .isInstanceOf(InvalidDomainValueException.class);
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), new Slug("p"), "P", "d", Money.of("1"),
                null, List.of(), List.of(), false, Instant.EPOCH))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void categoryRequiresIdSlugAndName() {
        assertThatThrownBy(() -> new Category(UUID.randomUUID(), new Slug("ropa"), ""))
                .isInstanceOf(InvalidDomainValueException.class);
        assertThatThrownBy(() -> new Category(null, new Slug("ropa"), "Ropa"))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void acceptsRelativeAndHttpsImagesOnly() {
        assertThat(productWithImages(List.of(ProductImage.ofPath("/images/a.svg"),
                ProductImage.ofPath("https://cdn.example.com/a.png"))).images()).hasSize(2);

        for (String image : List.of("http://cdn.example.com/a.png", "//evil.example.com/a.png", "javascript:alert(1)",
                "images/a.svg", "/con espacio.svg", "/" + "x".repeat(Product.MAX_IMAGE_LENGTH))) {
            assertThatThrownBy(() -> productWithImages(List.of(ProductImage.ofPath(image))))
                    .as(image)
                    .isInstanceOf(InvalidDomainValueException.class);
        }
    }

    @Test
    void rejectsTooManyImagesAndVariants() {
        assertThatThrownBy(() -> productWithImages(java.util.Collections.nCopies(Product.MAX_IMAGES + 1, ProductImage.ofPath("/a.svg"))))
                .isInstanceOf(InvalidDomainValueException.class);
        List<com.tiendaana.domain.model.Variant> variants = java.util.stream.IntStream.rangeClosed(0, Product.MAX_VARIANTS)
                .mapToObj(index -> variant("V" + index, 1)).toList();
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), new Slug("p"), "P", "d", Money.of("1"),
                Fixtures.category("ropa"), List.of(), variants, false, Instant.EPOCH))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsRepeatedVariantLabelsOrIds() {
        com.tiendaana.domain.model.Variant small = variant("S", 1);
        com.tiendaana.domain.model.Variant sameLabel = new com.tiendaana.domain.model.Variant(UUID.randomUUID(),
                small.kind(), "S", 2, null, null);

        assertThatThrownBy(() -> product("p", "ropa", small, sameLabel))
                .isInstanceOf(InvalidDomainValueException.class)
                .hasMessageContaining("etiqueta");
        assertThatThrownBy(() -> product("p", "ropa", small, small))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsTooLongDescription() {
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), new Slug("p"), "P",
                "x".repeat(Product.MAX_DESCRIPTION_LENGTH + 1), Money.of("1"), Fixtures.category("ropa"), List.of(),
                List.of(), false, Instant.EPOCH))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    private static Product productWithImages(List<ProductImage> images) {
        return new Product(UUID.randomUUID(), new Slug("p"), "P", "d", Money.of("1"), Fixtures.category("ropa"), images,
                List.of(), false, Instant.EPOCH);
    }
}
