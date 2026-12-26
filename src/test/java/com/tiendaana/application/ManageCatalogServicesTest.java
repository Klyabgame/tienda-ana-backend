package com.tiendaana.application;

import static com.tiendaana.support.Fixtures.category;
import static com.tiendaana.support.Fixtures.product;
import static com.tiendaana.support.Fixtures.variant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tiendaana.application.command.CategoryCommand;
import com.tiendaana.application.command.ProductCommand;
import com.tiendaana.application.command.VariantCommand;
import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.application.port.out.ImageUrlResolverPort;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.application.service.ManageCategoriesService;
import com.tiendaana.application.service.ManageProductsService;
import com.tiendaana.domain.exception.CategoryNotFoundException;
import com.tiendaana.domain.exception.ConflictException;
import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.exception.ProductNotFoundException;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.domain.model.VariantKind;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ManageCatalogServicesTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final Category ROPA = category("ropa");

    @Mock
    private ProductRepositoryPort products;

    @Mock
    private CategoryRepositoryPort categories;

    @Mock
    private ImageUrlResolverPort imageUrls;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private ManageProductsService productService() {
        return new ManageProductsService(products, categories, imageUrls, clock);
    }

    private static ProductCommand command(String slug, UUID categoryId, VariantCommand... variants) {
        return new ProductCommand(slug, "Vestido", "Descripción", new BigDecimal("99.5"), categoryId,
                List.of("/images/a.svg"), List.of(variants), true);
    }

    private static VariantCommand variantCommand(UUID id, String label) {
        return new VariantCommand(id, VariantKind.SIZE, label, 3, null, null);
    }

    @Test
    void createBuildsTheProductWithNewIdsAndTheClockTimestamp() {
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));
        when(products.existsBySlugAndIdNot(anyString(), any())).thenReturn(false);
        when(products.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        UUID clientProvidedId = UUID.randomUUID();

        Product created = productService().create(command("vestido", ROPA.id(), variantCommand(clientProvidedId, "S")));

        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.price().amount()).isEqualByComparingTo("99.50");
        assertThat(created.category()).isEqualTo(ROPA);
        assertThat(created.featured()).isTrue();
        assertThat(created.variants()).singleElement().satisfies(variant -> {
            assertThat(variant.id()).isNotEqualTo(clientProvidedId);
            assertThat(variant.priceDelta()).isNull();
        });
    }

    @Test
    void imageReferencesBecomeStoredFilesOnlyWhenTheyPointToTheStorage() {
        UUID fileId = UUID.randomUUID();
        String storageUrl = "https://storage.example/f/" + fileId;
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));
        when(imageUrls.fileIdOf(any())).thenAnswer(invocation ->
                storageUrl.equals(invocation.getArgument(0)) ? Optional.of(fileId) : Optional.empty());
        when(products.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        ProductCommand command = new ProductCommand("vestido", "Vestido", "d", new BigDecimal("10"), ROPA.id(),
                List.of("/images/a.svg", storageUrl, "https://cdn.example.com/x.png"), List.of(), false);

        Product created = productService().create(command);

        assertThat(created.images()).containsExactly(
                ProductImage.ofPath("/images/a.svg"),
                ProductImage.ofStoredFile(fileId),
                ProductImage.ofPath("https://cdn.example.com/x.png"));
    }

    @Test
    void createRejectsUnknownCategoryAsInvalidInput() {
        UUID missing = UUID.randomUUID();
        when(categories.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService().create(command("vestido", missing)))
                .isInstanceOf(InvalidDomainValueException.class)
                .hasMessageContaining(missing.toString());
        verify(products, never()).save(any());
    }

    @Test
    void createRejectsATakenSlug() {
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));
        when(products.existsBySlugAndIdNot(anyString(), any())).thenReturn(true);

        assertThatThrownBy(() -> productService().create(command("vestido", ROPA.id())))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("vestido");
        verify(products, never()).save(any());
    }

    @Test
    void createPropagatesDomainValidationErrors() {
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));

        assertThatThrownBy(() -> productService().create(command("Slug Inválido", ROPA.id())))
                .isInstanceOf(InvalidDomainValueException.class);
        verify(products, never()).save(any());
    }

    @Test
    void createMapsPriceDeltaWhenPresent() {
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));
        when(products.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        VariantCommand withDelta = new VariantCommand(null, VariantKind.VOLUME, "100 ml", 1, null, new BigDecimal("-5"));

        Product created = productService().create(command("perfume", ROPA.id(), withDelta));

        assertThat(created.variants().getFirst().priceDelta().amount()).isEqualByComparingTo("-5.00");
    }

    @Test
    void updateKeepsCreationDateAndOnlyReusesVariantIdsOfTheSameProduct() {
        Product current = product("vestido", "ropa", variant("S", 1), variant("M", 2));
        UUID keptId = current.variants().getFirst().id();
        UUID foreignId = UUID.randomUUID();
        when(products.findById(current.id())).thenReturn(Optional.of(current));
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));
        when(products.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Product updated = productService().update(current.id(),
                command("vestido", ROPA.id(), variantCommand(keptId, "S"), variantCommand(foreignId, "XL")));

        assertThat(updated.id()).isEqualTo(current.id());
        assertThat(updated.createdAt()).isEqualTo(current.createdAt());
        assertThat(updated.variants()).extracting(Variant::id).contains(keptId).doesNotContain(foreignId);
        assertThat(updated.variants()).extracting(Variant::label).containsExactly("S", "XL");
        ArgumentCaptor<UUID> excludedId = ArgumentCaptor.forClass(UUID.class);
        verify(products).existsBySlugAndIdNot(anyString(), excludedId.capture());
        assertThat(excludedId.getValue()).isEqualTo(current.id());
    }

    @Test
    void updateAndDeleteFailWhenTheProductDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(products.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService().update(id, command("x", ROPA.id())))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining(id.toString());
        assertThatThrownBy(() -> productService().delete(id)).isInstanceOf(ProductNotFoundException.class);
        verify(products, never()).deleteById(any());
    }

    @Test
    void deleteRemovesAnExistingProduct() {
        Product current = product("vestido", "ropa");
        when(products.findById(current.id())).thenReturn(Optional.of(current));

        productService().delete(current.id());

        verify(products).deleteById(current.id());
    }

    @Test
    void categoryCreateAndUpdateCheckSlugUniqueness() {
        ManageCategoriesService service = new ManageCategoriesService(categories);
        when(categories.existsBySlugAndIdNot(anyString(), any())).thenReturn(false);
        when(categories.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Category created = service.create(new CategoryCommand("accesorios", "Accesorios"));
        when(categories.findById(created.id())).thenReturn(Optional.of(created));
        Category updated = service.update(created.id(), new CategoryCommand("joyas", "Joyas"));

        assertThat(created.slug().value()).isEqualTo("accesorios");
        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.name()).isEqualTo("Joyas");
    }

    @Test
    void categoryRejectsATakenSlug() {
        when(categories.existsBySlugAndIdNot(anyString(), any())).thenReturn(true);

        assertThatThrownBy(() -> new ManageCategoriesService(categories).create(new CategoryCommand("ropa", "Ropa")))
                .isInstanceOf(ConflictException.class);
        verify(categories, never()).save(any());
    }

    @Test
    void categoryUpdateAndDeleteFailWhenMissing() {
        UUID id = UUID.randomUUID();
        when(categories.findById(id)).thenReturn(Optional.empty());
        ManageCategoriesService service = new ManageCategoriesService(categories);

        assertThatThrownBy(() -> service.update(id, new CategoryCommand("a", "A")))
                .isInstanceOf(CategoryNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void categoryWithProductsCannotBeDeleted() {
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));
        when(categories.hasProducts(ROPA.id())).thenReturn(true);

        assertThatThrownBy(() -> new ManageCategoriesService(categories).delete(ROPA.id()))
                .isInstanceOf(ConflictException.class);
        verify(categories, never()).deleteById(any());
    }

    @Test
    void emptyCategoryIsDeleted() {
        when(categories.findById(ROPA.id())).thenReturn(Optional.of(ROPA));
        when(categories.hasProducts(ROPA.id())).thenReturn(false);

        new ManageCategoriesService(categories).delete(ROPA.id());

        verify(categories).deleteById(ROPA.id());
    }
}
