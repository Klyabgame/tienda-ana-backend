package com.tiendaana.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductQuery;
import com.tiendaana.application.query.ProductSort;
import java.util.List;
import org.junit.jupiter.api.Test;

class QueryModelsTest {

    @Test
    void queryClampsPageAndPageSizeAndDefaultsSort() {
        ProductQuery tooSmall = new ProductQuery(null, null, null, -5, 0);
        ProductQuery tooBig = new ProductQuery(null, null, ProductSort.NAME_ASC, 3, 500);

        assertThat(tooSmall.page()).isEqualTo(1);
        assertThat(tooSmall.pageSize()).isEqualTo(ProductQuery.MIN_PAGE_SIZE);
        assertThat(tooSmall.sort()).isEqualTo(ProductSort.RELEVANCE);
        assertThat(tooBig.pageSize()).isEqualTo(ProductQuery.MAX_PAGE_SIZE);
        assertThat(tooBig.sort()).isEqualTo(ProductSort.NAME_ASC);
    }

    @Test
    void filterSplitsSearchIntoNormalizedTerms() {
        ProductFilter filter = ProductFilter.of("  ÁMBAR   Otoño ", "  colonias ");

        assertThat(filter.searchTerms()).containsExactly("ambar", "otono");
        assertThat(filter.categorySlug()).isEqualTo("colonias");
        assertThat(filter.excludedSlug()).isNull();
    }

    @Test
    void filterTreatsBlankValuesAsAbsent() {
        ProductFilter filter = ProductFilter.of("   ", " ");
        ProductFilter nullSearch = ProductFilter.of(null, null);

        assertThat(filter.searchTerms()).isEmpty();
        assertThat(filter.categorySlug()).isNull();
        assertThat(nullSearch.searchTerms()).isEmpty();
    }

    @Test
    void relatedFilterExcludesProduct() {
        ProductFilter filter = ProductFilter.relatedTo("ropa", "falda-plisada");

        assertThat(filter.categorySlug()).isEqualTo("ropa");
        assertThat(filter.excludedSlug()).isEqualTo("falda-plisada");
        assertThat(filter.searchTerms()).isEmpty();
    }

    @Test
    void pageResultComputesTotalPagesWithMinimumOfOne() {
        assertThat(PageResult.of(List.of(), 0, 1, 6).totalPages()).isEqualTo(1);
        assertThat(PageResult.of(List.of(1), 12, 1, 6).totalPages()).isEqualTo(2);
        assertThat(PageResult.of(List.of(1), 13, 1, 6).totalPages()).isEqualTo(3);
    }

    @Test
    void pageResultDetectsPagesBeyondTheLast() {
        assertThat(PageResult.of(List.of(), 12, 3, 6).isBeyondLastPage()).isTrue();
        assertThat(PageResult.of(List.of(), 12, 2, 6).isBeyondLastPage()).isFalse();
    }
}
