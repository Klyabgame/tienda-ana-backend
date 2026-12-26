package com.tiendaana.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.RefreshToken;
import com.tiendaana.domain.model.Role;
import com.tiendaana.domain.model.Slug;
import com.tiendaana.domain.model.User;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.domain.model.VariantKind;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.AuthPersistenceMapper;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.CatalogPersistenceMapper;
import com.tiendaana.support.PostgresContainerSupport;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("local")
@Import({ProductPersistenceAdapter.class, CategoryPersistenceAdapter.class, UserPersistenceAdapter.class,
        RefreshTokenPersistenceAdapter.class, CatalogPersistenceMapper.class, AuthPersistenceMapper.class})
class WritePersistenceIT extends PostgresContainerSupport {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

    @Autowired
    private ProductPersistenceAdapter products;

    @Autowired
    private CategoryPersistenceAdapter categories;

    @Autowired
    private UserPersistenceAdapter users;

    @Autowired
    private RefreshTokenPersistenceAdapter refreshTokens;

    @Autowired
    private EntityManager entityManager;

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private long count(String table, String column, UUID id) {
        return ((Number) entityManager
                .createNativeQuery("select count(*) from " + table + " where " + column + " = :id")
                .setParameter("id", id)
                .getSingleResult()).longValue();
    }

    private Category ropa() {
        return categories.findAll().stream().filter(category -> category.slug().value().equals("ropa")).findFirst()
                .orElseThrow();
    }

    private static Variant variant(UUID id, VariantKind kind, String label, int stock, String colorHex, String delta) {
        return new Variant(id, kind, label, stock, colorHex, delta == null ? null : Money.of(delta));
    }

    private Product newProduct(UUID id, String slug, List<String> images, List<Variant> variants) {
        return newProductWithImages(id, slug, images.stream().map(ProductImage::ofPath).toList(), variants);
    }

    private Product newProductWithImages(UUID id, String slug, List<ProductImage> images, List<Variant> variants) {
        return new Product(id, new Slug(slug), "Producto " + slug, "Descripción", Money.of("59.90"), ropa(), images,
                variants, true, NOW);
    }

    @Test
    void createsAProductWithImagesAndVariantsInOrder() {
        UUID id = UUID.randomUUID();
        Product saved = products.save(newProduct(id, "it-vestido", List.of("/a.svg", "/b.svg"), List.of(
                variant(UUID.randomUUID(), VariantKind.COLOR, "Negro", 2, "#000000", null),
                variant(UUID.randomUUID(), VariantKind.COLOR, "Rojo", 4, "#ff0000", "5.50"))));
        flushAndClear();

        Product reloaded = products.findBySlug("it-vestido").orElseThrow();

        assertThat(saved.id()).isEqualTo(id);
        assertThat(reloaded.price().amount()).isEqualByComparingTo("59.90");
        assertThat(reloaded.category().slug().value()).isEqualTo("ropa");
        assertThat(reloaded.featured()).isTrue();
        assertThat(reloaded.createdAt()).isEqualTo(NOW);
        assertThat(reloaded.images()).containsExactly(ProductImage.ofPath("/a.svg"), ProductImage.ofPath("/b.svg"));
        assertThat(reloaded.variants()).extracting(Variant::label).containsExactly("Negro", "Rojo");
        assertThat(reloaded.variants().get(1).priceDelta().amount()).isEqualByComparingTo("5.50");
        assertThat(reloaded.stock()).isEqualTo(6);
        assertThat(products.findById(id)).isPresent();
    }

    @Test
    void storesPathsAndStorageFilesSideBySideKeepingTheirOrder() {
        UUID id = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        products.save(newProductWithImages(id, "it-mixto", List.of(
                ProductImage.ofPath("/images/viejo.svg"), ProductImage.ofStoredFile(fileId),
                ProductImage.ofPath("https://cdn.example.com/x.png")), List.of()));
        flushAndClear();

        Product reloaded = products.findById(id).orElseThrow();

        assertThat(reloaded.images()).containsExactly(
                ProductImage.ofPath("/images/viejo.svg"), ProductImage.ofStoredFile(fileId),
                ProductImage.ofPath("https://cdn.example.com/x.png"));
        assertThat(count("product_image", "file_id", fileId)).isEqualTo(1);
    }

    @Test
    void theDatabaseRejectsAnImageWithBothSources() {
        assertThatThrownBy(() -> insertRawImage("'/a.svg', gen_random_uuid()"))
                .hasMessageContaining("ck_product_image_source");
    }

    @Test
    void theDatabaseRejectsAnImageWithNoSource() {
        assertThatThrownBy(() -> insertRawImage("null, null")).hasMessageContaining("ck_product_image_source");
    }

    private void insertRawImage(String values) {
        UUID id = UUID.randomUUID();
        products.save(newProduct(id, "it-check", List.of(), List.of()));
        flushAndClear();
        entityManager.createNativeQuery(
                "insert into product_image (product_id, position, url, file_id) values (:id, 0, " + values + ")")
                .setParameter("id", id)
                .executeUpdate();
        entityManager.flush();
    }

    @Test
    void updateReconcilesVariantsReordersAndReplacesImages() {
        UUID id = UUID.randomUUID();
        UUID keptId = UUID.randomUUID();
        UUID removedId = UUID.randomUUID();
        products.save(newProduct(id, "it-falda", List.of("/a.svg", "/b.svg", "/c.svg"), List.of(
                variant(keptId, VariantKind.SIZE, "S", 1, null, null),
                variant(removedId, VariantKind.SIZE, "M", 2, null, null))));
        flushAndClear();

        UUID addedId = UUID.randomUUID();
        Product edited = new Product(id, new Slug("it-falda-v2"), "Falda nueva", "Otra", Money.of("70"), ropa(),
                List.of(ProductImage.ofPath("/z.svg")), List.of(
                        variant(addedId, VariantKind.SIZE, "M", 9, null, null),
                        variant(keptId, VariantKind.SIZE, "S", 7, null, "-2.00")),
                false, NOW);
        products.save(edited);
        flushAndClear();

        Product reloaded = products.findById(id).orElseThrow();
        assertThat(reloaded.slug().value()).isEqualTo("it-falda-v2");
        assertThat(reloaded.name()).isEqualTo("Falda nueva");
        assertThat(reloaded.featured()).isFalse();
        assertThat(reloaded.images()).containsExactly(ProductImage.ofPath("/z.svg"));
        assertThat(reloaded.variants()).extracting(Variant::id).containsExactly(addedId, keptId);
        assertThat(reloaded.variants().get(1).stock()).isEqualTo(7);
        assertThat(reloaded.variants().get(1).priceDelta().amount()).isEqualByComparingTo("-2.00");
        assertThat(count("variant", "id", removedId)).isZero();
    }

    @Test
    void reusingALabelOfARemovedVariantDoesNotViolateTheUniqueConstraint() {
        UUID id = UUID.randomUUID();
        products.save(newProduct(id, "it-blusa", List.of(), List.of(
                variant(UUID.randomUUID(), VariantKind.SIZE, "S", 1, null, null))));
        flushAndClear();

        products.save(newProduct(id, "it-blusa", List.of(), List.of(
                variant(UUID.randomUUID(), VariantKind.SIZE, "S", 5, null, null))));
        flushAndClear();

        assertThat(products.findById(id).orElseThrow().variants()).singleElement()
                .satisfies(variant -> assertThat(variant.stock()).isEqualTo(5));
    }

    @Test
    void deleteRemovesImagesAndVariantsToo() {
        UUID id = UUID.randomUUID();
        products.save(newProduct(id, "it-borrar", List.of("/a.svg"), List.of(
                variant(UUID.randomUUID(), VariantKind.SIZE, "S", 1, null, null))));
        flushAndClear();

        products.deleteById(id);
        flushAndClear();

        assertThat(products.findById(id)).isEmpty();
        assertThat(count("variant", "product_id", id)).isZero();
        assertThat(count("product_image", "product_id", id)).isZero();
    }

    @Test
    void detectsSlugCollisionsExcludingTheProductItself() {
        UUID id = UUID.randomUUID();
        products.save(newProduct(id, "it-slug", List.of(), List.of()));
        flushAndClear();

        assertThat(products.existsBySlugAndIdNot("it-slug", UUID.randomUUID())).isTrue();
        assertThat(products.existsBySlugAndIdNot("it-slug", id)).isFalse();
        assertThat(products.existsBySlugAndIdNot("it-otro", id)).isFalse();
    }

    @Test
    void categoriesCanBeCreatedRenamedAndDeletedUnlessTheyHaveProducts() {
        UUID id = UUID.randomUUID();
        categories.save(new Category(id, new Slug("it-accesorios"), "Accesorios"));
        flushAndClear();
        categories.save(new Category(id, new Slug("it-joyas"), "Joyas"));
        flushAndClear();

        Category renamed = categories.findById(id).orElseThrow();
        assertThat(renamed.slug().value()).isEqualTo("it-joyas");
        assertThat(renamed.name()).isEqualTo("Joyas");
        assertThat(categories.existsBySlugAndIdNot("it-joyas", UUID.randomUUID())).isTrue();
        assertThat(categories.existsBySlugAndIdNot("it-joyas", id)).isFalse();
        assertThat(categories.hasProducts(id)).isFalse();
        assertThat(categories.hasProducts(ropa().id())).isTrue();

        categories.deleteById(id);
        flushAndClear();
        assertThat(categories.findById(id)).isEmpty();
    }

    @Test
    void usersAreStoredWithUniqueEmails() {
        User ana = new User(UUID.randomUUID(), "it-ana@b.co", "Ana", "$hash", Role.EDITOR, true, NOW);
        long before = users.count();

        users.save(ana);
        flushAndClear();

        User reloaded = users.findByEmail("it-ana@b.co").orElseThrow();
        assertThat(reloaded).isEqualTo(ana);
        assertThat(users.findById(ana.id())).isPresent();
        assertThat(users.existsByEmail("it-ana@b.co")).isTrue();
        assertThat(users.existsByEmail("nadie@b.co")).isFalse();
        assertThat(users.count()).isEqualTo(before + 1);
        assertThatThrownBy(() -> users.save(
                new User(UUID.randomUUID(), "it-ana@b.co", "Otra", "$h", Role.ADMIN, true, NOW)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refreshTokensRotateOnlyOnceAndFamiliesCanBeRevoked() {
        User ana = users.save(new User(UUID.randomUUID(), "it-token@b.co", "Ana", "$hash", Role.ADMIN, true, NOW));
        UUID family = UUID.randomUUID();
        RefreshToken first = token(ana, family, "hash-1");
        RefreshToken second = token(ana, family, "hash-2");
        RefreshToken third = token(ana, family, "hash-3");
        refreshTokens.save(first);
        flushAndClear();

        assertThat(refreshTokens.rotate(first.id(), second, NOW)).isTrue();
        assertThat(refreshTokens.rotate(first.id(), third, NOW)).isFalse();
        flushAndClear();

        assertThat(refreshTokens.findByTokenHash("hash-1")).get()
                .satisfies(stored -> assertThat(stored.revokedAt()).isEqualTo(NOW));
        assertThat(refreshTokens.findByTokenHash("hash-2")).get()
                .satisfies(stored -> assertThat(stored.isRevoked()).isFalse());
        assertThat(refreshTokens.findByTokenHash("hash-3")).isEmpty();

        refreshTokens.revokeFamily(family, NOW.plusSeconds(5));
        flushAndClear();

        assertThat(refreshTokens.findByTokenHash("hash-2")).get()
                .satisfies(stored -> assertThat(stored.revokedAt()).isEqualTo(NOW.plusSeconds(5)));
        assertThat(refreshTokens.findByTokenHash("hash-1")).get()
                .satisfies(stored -> assertThat(stored.revokedAt()).isEqualTo(NOW));
    }

    private static RefreshToken token(User user, UUID family, String hash) {
        return new RefreshToken(UUID.randomUUID(), user.id(), family, hash, NOW, NOW.plusSeconds(3600), null);
    }
}
