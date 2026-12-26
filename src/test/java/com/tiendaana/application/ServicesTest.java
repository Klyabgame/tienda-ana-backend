package com.tiendaana.application;

import static com.tiendaana.support.Fixtures.category;
import static com.tiendaana.support.Fixtures.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.application.query.ProductQuery;
import com.tiendaana.application.query.ProductSort;
import com.tiendaana.application.service.GetProductBySlugService;
import com.tiendaana.application.service.GetRelatedProductsService;
import com.tiendaana.application.service.ListCategoriesService;
import com.tiendaana.application.service.ListProductsService;
import com.tiendaana.domain.exception.ProductNotFoundException;
import com.tiendaana.domain.model.Product;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ServicesTest {

    private static final Product FALDA = product("falda-plisada", "ropa");

    @Mock
    private ProductRepositoryPort products;

    @Mock
    private CategoryRepositoryPort categories;

    @Test
    void listReturnsTheRepositoryPageWhenWithinRange() {
        PageResult<Product> page = PageResult.of(List.of(FALDA), 7, 2, 6);
        when(products.search(any(), eq(ProductSort.PRICE_ASC), eq(2), eq(6))).thenReturn(page);

        PageResult<Product> result = new ListProductsService(products)
                .list(new ProductQuery("falda", "ropa", ProductSort.PRICE_ASC, 2, 6));

        assertThat(result).isSameAs(page);
        ArgumentCaptor<ProductFilter> filter = ArgumentCaptor.forClass(ProductFilter.class);
        verify(products).search(filter.capture(), eq(ProductSort.PRICE_ASC), eq(2), eq(6));
        assertThat(filter.getValue().searchTerms()).containsExactly("falda");
        assertThat(filter.getValue().categorySlug()).isEqualTo("ropa");
    }

    @Test
    void listClampsPageBeyondTheLastToTheLastPage() {
        PageResult<Product> beyond = PageResult.of(List.of(), 7, 9, 6);
        PageResult<Product> last = PageResult.of(List.of(FALDA), 7, 2, 6);
        when(products.search(any(), any(), eq(9), eq(6))).thenReturn(beyond);
        when(products.search(any(), any(), eq(2), eq(6))).thenReturn(last);

        PageResult<Product> result = new ListProductsService(products)
                .list(new ProductQuery(null, null, null, 9, 6));

        assertThat(result.page()).isEqualTo(2);
        assertThat(result.items()).containsExactly(FALDA);
    }

    @Test
    void listFallsBackToFirstPageWhenThereAreNoResults() {
        PageResult<Product> empty = PageResult.of(List.of(), 0, 4, 6);
        PageResult<Product> firstEmpty = PageResult.of(List.of(), 0, 1, 6);
        when(products.search(any(), any(), eq(4), anyInt())).thenReturn(empty);
        when(products.search(any(), any(), eq(1), anyInt())).thenReturn(firstEmpty);

        PageResult<Product> result = new ListProductsService(products)
                .list(new ProductQuery("nada", null, null, 4, 6));

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
    }

    @Test
    void getBySlugReturnsTheProduct() {
        when(products.findBySlug("falda-plisada")).thenReturn(Optional.of(FALDA));

        assertThat(new GetProductBySlugService(products).getBySlug("falda-plisada")).isSameAs(FALDA);
    }

    @Test
    void getBySlugFailsWhenMissing() {
        when(products.findBySlug("nada")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new GetProductBySlugService(products).getBySlug("nada"))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("nada");
    }

    @Test
    void relatedSearchesTheSameCategoryExcludingTheProduct() {
        Product other = product("blusa-de-lino", "ropa");
        when(products.findBySlug("falda-plisada")).thenReturn(Optional.of(FALDA));
        when(products.search(any(), eq(ProductSort.RELEVANCE), eq(1), eq(4)))
                .thenReturn(PageResult.of(List.of(other), 1, 1, 4));

        List<Product> related = new GetRelatedProductsService(products).getRelated("falda-plisada", 4);

        assertThat(related).containsExactly(other);
        ArgumentCaptor<ProductFilter> filter = ArgumentCaptor.forClass(ProductFilter.class);
        verify(products).search(filter.capture(), eq(ProductSort.RELEVANCE), eq(1), eq(4));
        assertThat(filter.getValue().categorySlug()).isEqualTo("ropa");
        assertThat(filter.getValue().excludedSlug()).isEqualTo("falda-plisada");
    }

    @Test
    void relatedIsEmptyWhenTheProductDoesNotExist() {
        when(products.findBySlug("nada")).thenReturn(Optional.empty());

        assertThat(new GetRelatedProductsService(products).getRelated("nada", 4)).isEmpty();
        verify(products, never()).search(any(), any(), anyInt(), anyInt());
    }

    @Test
    void relatedClampsTheLimit() {
        when(products.findBySlug("falda-plisada")).thenReturn(Optional.of(FALDA));
        when(products.search(any(), any(), anyInt(), anyInt())).thenReturn(PageResult.of(List.of(), 0, 1, 1));

        new GetRelatedProductsService(products).getRelated("falda-plisada", 1000);

        verify(products).search(any(), any(), eq(1), eq(ProductQuery.MAX_PAGE_SIZE));
    }

    @Test
    void listCategoriesDelegatesToTheRepository() {
        when(categories.findAll()).thenReturn(List.of(category("ropa")));

        assertThat(new ListCategoriesService(categories).list()).containsExactly(category("ropa"));
    }
}
