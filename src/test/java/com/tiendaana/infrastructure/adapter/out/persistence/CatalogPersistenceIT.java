package com.tiendaana.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductSort;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.domain.model.VariantKind;
import com.tiendaana.infrastructure.adapter.out.persistence.mapper.CatalogPersistenceMapper;
import com.tiendaana.support.PostgresContainerSupport;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("local")
@Import({ProductPersistenceAdapter.class, CategoryPersistenceAdapter.class, CatalogPersistenceMapper.class})
class CatalogPersistenceIT extends PostgresContainerSupport {

    private static final int SEED_PRODUCTS = 12;

    @Autowired
    private ProductPersistenceAdapter products;

    @Autowired
    private CategoryPersistenceAdapter categories;

    @Autowired
    private EntityManager entityManager;

    private List<String> names(PageResult<Product> page) {
        return page.items().stream().map(Product::name).toList();
    }

    private PageResult<Product> search(String text, String category, ProductSort sort, int page, int size) {
        return products.search(ProductFilter.of(text, category), sort, page, size);
    }

    @Test
    void listsSeedCategoriesAlphabetically() {
        assertThat(categories.findAll()).extracting(category -> category.slug().value())
                .containsExactly("colonias", "cremas", "ropa");
        assertThat(categories.findAll()).extracting(Category::name).containsExactly("Colonias", "Cremas", "Ropa");
    }

    @Test
    void relevanceListsFeaturedFirstThenSpanishNameOrder() {
        PageResult<Product> page = search(null, null, ProductSort.RELEVANCE, 1, 50);

        assertThat(page.total()).isEqualTo(SEED_PRODUCTS);
        assertThat(names(page)).containsExactly(
                "Cardigan de Punto", "Crema Facial Vitamina C", "Crema Hidratante de Aloe", "Rosa Nocturna",
                "Vainilla Dorada", "Vestido Floral Midi",
                "Ámbar de Otoño", "Blusa de Lino", "Brisa de Verano", "Crema Corporal Karité",
                "Crema de Manos Lavanda", "Falda Plisada");
    }

    @Test
    void nameSortUsesSpanishCollationSoAccentedInitialsSortWithTheirLetter() {
        assertThat(names(search(null, null, ProductSort.NAME_ASC, 1, 3)))
                .containsExactly("Ámbar de Otoño", "Blusa de Lino", "Brisa de Verano");
    }

    @Test
    void priceSortsTieBreakByName() {
        List<String> ascending = names(search(null, null, ProductSort.PRICE_ASC, 1, 3));
        List<String> descending = names(search(null, null, ProductSort.PRICE_DESC, 1, 3));

        assertThat(ascending).containsExactly("Crema de Manos Lavanda", "Crema Hidratante de Aloe",
                "Crema Corporal Karité");
        assertThat(descending).containsExactly("Vestido Floral Midi", "Cardigan de Punto", "Falda Plisada");
    }

    @Test
    void searchIgnoresAccentsAndCase() {
        assertThat(names(search("AMBAR otono", null, ProductSort.RELEVANCE, 1, 6))).containsExactly("Ámbar de Otoño");
        assertThat(names(search("karite", null, ProductSort.RELEVANCE, 1, 6)))
                .containsExactly("Crema Hidratante de Aloe", "Crema Corporal Karité");
    }

    @Test
    void searchRequiresAllTermsAcrossNameDescriptionCategoryAndVariants() {
        assertThat(search("rosa nocturna", null, ProductSort.RELEVANCE, 1, 6).total()).isEqualTo(1);
        assertThat(search("rosa zzz", null, ProductSort.RELEVANCE, 1, 6).total()).isZero();
        assertThat(names(search("terracota", null, ProductSort.RELEVANCE, 1, 6))).containsExactly("Cardigan de Punto");
        assertThat(search("colonias", null, ProductSort.RELEVANCE, 1, 6).total()).isEqualTo(4);
        assertThat(names(search("lavanda 75", null, ProductSort.RELEVANCE, 1, 6))).containsExactly("Crema de Manos Lavanda");
    }

    @Test
    void searchTreatsLikeWildcardsLiterally() {
        assertThat(search("%", null, ProductSort.RELEVANCE, 1, 6).total()).isZero();
        assertThat(search("_", null, ProductSort.RELEVANCE, 1, 6).total()).isZero();
    }

    @Test
    void categoryFilterRestrictsResultsAndUnknownCategoryIsEmpty() {
        assertThat(search(null, "ropa", ProductSort.RELEVANCE, 1, 50).total()).isEqualTo(4);
        assertThat(search(null, "no-existe", ProductSort.RELEVANCE, 1, 50).total()).isZero();
        assertThat(search("rosa", "ropa", ProductSort.RELEVANCE, 1, 50).total()).isZero();
    }

    @Test
    void paginationIsResolvedInTheDatabase() {
        PageResult<Product> second = search(null, null, ProductSort.NAME_ASC, 2, 5);

        assertThat(second.items()).hasSize(5);
        assertThat(second.total()).isEqualTo(SEED_PRODUCTS);
        assertThat(second.totalPages()).isEqualTo(3);
        assertThat(second.page()).isEqualTo(2);
        assertThat(search(null, null, ProductSort.NAME_ASC, 3, 5).items()).hasSize(2);
    }

    @Test
    void relatedFilterExcludesTheReferenceProduct() {
        PageResult<Product> page = products.search(
                ProductFilter.relatedTo("ropa", "falda-plisada"), ProductSort.RELEVANCE, 1, 4);

        assertThat(names(page)).containsExactly("Cardigan de Punto", "Vestido Floral Midi", "Blusa de Lino");
    }

    @Test
    void findBySlugMapsImagesVariantsAndComputedStock() {
        Product cardigan = products.findBySlug("cardigan-de-punto").orElseThrow();

        assertThat(cardigan.images()).extracting(ProductImage::path).containsExactly(
                "/images/products/cardigan-de-punto-1.svg", "/images/products/cardigan-de-punto-2.svg");
        assertThat(cardigan.variants()).extracting(Variant::label).containsExactly("Arena", "Terracota", "Negro");
        assertThat(cardigan.variants()).allSatisfy(variant -> assertThat(variant.kind()).isEqualTo(VariantKind.COLOR));
        assertThat(cardigan.variants().getFirst().colorHex()).isEqualTo("#d8c3a5");
        assertThat(cardigan.stock()).isEqualTo(5);
        assertThat(cardigan.price().amount()).isEqualByComparingTo("119");
        assertThat(cardigan.createdAt()).hasToString("2026-03-20T00:00:00Z");

        Product rosa = products.findBySlug("rosa-nocturna").orElseThrow();
        assertThat(rosa.variants().get(1).priceDelta().amount()).isEqualByComparingTo("40");
        assertThat(rosa.variants().getFirst().priceDelta()).isNull();
        assertThat(products.findBySlug("no-existe")).isEmpty();
    }

    @Test
    void listingAvoidsNPlusOneQueries() {
        entityManager.clear();
        Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        search(null, null, ProductSort.RELEVANCE, 1, 50);

        assertThat(statistics.getPrepareStatementCount())
                .as("consultas ejecutadas para listar 12 productos con imágenes y variantes")
                .isLessThanOrEqualTo(4);
    }
}
