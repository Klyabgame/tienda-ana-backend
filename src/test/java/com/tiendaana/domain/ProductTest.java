package com.tiendaana.domain;

import static com.tiendaana.support.Fixtures.product;
import static com.tiendaana.support.Fixtures.variant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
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
        List<String> images = new ArrayList<>(List.of("/a.svg"));
        Product product = new Product(UUID.randomUUID(), new Slug("p"), "P", "d", Money.of("1"),
                Fixtures.category("ropa"), images, List.of(), false, Instant.EPOCH);
        images.add("/b.svg");

        assertThat(product.images()).containsExactly("/a.svg");
        assertThatThrownBy(() -> product.images().add("/c.svg")).isInstanceOf(UnsupportedOperationException.class);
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
}
