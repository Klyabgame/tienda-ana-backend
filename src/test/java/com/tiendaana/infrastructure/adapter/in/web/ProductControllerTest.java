package com.tiendaana.infrastructure.adapter.in.web;

import static com.tiendaana.support.Fixtures.category;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiendaana.application.port.in.GetProductBySlugUseCase;
import com.tiendaana.application.port.in.GetRelatedProductsUseCase;
import com.tiendaana.application.port.in.ListCategoriesUseCase;
import com.tiendaana.application.port.in.ListProductsUseCase;
import com.tiendaana.application.query.PageResult;
import com.tiendaana.application.query.ProductQuery;
import com.tiendaana.application.query.ProductSort;
import com.tiendaana.domain.exception.ProductNotFoundException;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.ProductImage;
import com.tiendaana.domain.model.Slug;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.domain.model.VariantKind;
import com.tiendaana.infrastructure.adapter.in.web.dto.CatalogResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.security.ProblemDetailSecurityHandler;
import com.tiendaana.infrastructure.config.JwtConfig;
import com.tiendaana.infrastructure.config.SecurityConfig;
import com.tiendaana.infrastructure.config.StorageConfig;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ProductController.class, CategoryController.class})
@Import({SecurityConfig.class, JwtConfig.class, StorageConfig.class, ProblemDetailSecurityHandler.class, GlobalExceptionHandler.class,
        CatalogResponseMapper.class})
@ActiveProfiles("local")
class ProductControllerTest {

    private static final String PRODUCTS = "/api/v1/products";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ListProductsUseCase listProducts;

    @MockitoBean
    private GetProductBySlugUseCase getProductBySlug;

    @MockitoBean
    private GetRelatedProductsUseCase getRelatedProducts;

    @MockitoBean
    private ListCategoriesUseCase listCategories;

    private static Product cardigan() {
        Variant arena = new Variant(UUID.randomUUID(), VariantKind.COLOR, "Arena", 3, "#d8c3a5", null);
        Variant negro = new Variant(UUID.randomUUID(), VariantKind.COLOR, "Negro", 0, "#2b2b2b", Money.of("10"));
        return new Product(UUID.fromString("3b241101-e2bb-4255-8caf-4136c566a962"), new Slug("cardigan-de-punto"),
                "Cardigan de Punto", "Abrigador", Money.of("119"), category("ropa"),
                List.of(ProductImage.ofPath("/images/products/cardigan-de-punto-1.svg")), List.of(arena, negro), true,
                Instant.parse("2026-03-20T00:00:00Z"));
    }

    @Test
    void listMatchesTheFrontendContract() throws Exception {
        when(listProducts.list(any())).thenReturn(PageResult.of(List.of(cardigan()), 1, 1, 6));

        mvc.perform(get(PRODUCTS))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("max-age=300")))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(6))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items[0].id").value("3b241101-e2bb-4255-8caf-4136c566a962"))
                .andExpect(jsonPath("$.items[0].slug").value("cardigan-de-punto"))
                .andExpect(jsonPath("$.items[0].price").value(119.0))
                .andExpect(jsonPath("$.items[0].category.slug").value("ropa"))
                .andExpect(jsonPath("$.items[0].images[0]").value("/images/products/cardigan-de-punto-1.svg"))
                .andExpect(jsonPath("$.items[0].stock").value(3))
                .andExpect(jsonPath("$.items[0].featured").value(true))
                .andExpect(jsonPath("$.items[0].createdAt").value("2026-03-20T00:00:00Z"))
                .andExpect(jsonPath("$.items[0].variants[0].kind").value("color"))
                .andExpect(jsonPath("$.items[0].variants[0].colorHex").value("#d8c3a5"))
                .andExpect(jsonPath("$.items[0].variants[0].priceDelta").doesNotExist())
                .andExpect(jsonPath("$.items[0].variants[1].priceDelta").value(10.0));
    }

    @Test
    void listTranslatesQueryParametersToTheUseCaseQuery() throws Exception {
        when(listProducts.list(any())).thenReturn(PageResult.of(List.of(), 0, 1, 10));

        mvc.perform(get(PRODUCTS)
                        .param("search", "rosa")
                        .param("categoria", "colonias")
                        .param("orden", "price-desc")
                        .param("pagina", "2")
                        .param("tamanio", "10"))
                .andExpect(status().isOk());

        ArgumentCaptor<ProductQuery> query = ArgumentCaptor.forClass(ProductQuery.class);
        verify(listProducts).list(query.capture());
        org.assertj.core.api.Assertions.assertThat(query.getValue())
                .isEqualTo(new ProductQuery("rosa", "colonias", ProductSort.PRICE_DESC, 2, 10));
    }

    @Test
    void listUsesDefaults() throws Exception {
        when(listProducts.list(any())).thenReturn(PageResult.of(List.of(), 0, 1, 6));

        mvc.perform(get(PRODUCTS)).andExpect(status().isOk());

        ArgumentCaptor<ProductQuery> query = ArgumentCaptor.forClass(ProductQuery.class);
        verify(listProducts).list(query.capture());
        org.assertj.core.api.Assertions.assertThat(query.getValue())
                .isEqualTo(new ProductQuery(null, null, ProductSort.RELEVANCE, 1, ProductQuery.DEFAULT_PAGE_SIZE));
    }

    @Test
    void invalidParametersReturnProblemDetail400() throws Exception {
        mvc.perform(get(PRODUCTS).param("tamanio", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Parámetros inválidos"))
                .andExpect(jsonPath("$.instance").value("/api/v1/products"))
                .andExpect(jsonPath("$.errors[0]").value(org.hamcrest.Matchers.startsWith("tamanio")));
        mvc.perform(get(PRODUCTS).param("pagina", "0")).andExpect(status().isBadRequest());
        mvc.perform(get(PRODUCTS).param("orden", "random")).andExpect(status().isBadRequest());
        mvc.perform(get(PRODUCTS).param("pagina", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("pagina: valor inválido"));
        mvc.perform(get(PRODUCTS + "/x/related").param("limit", "0")).andExpect(status().isBadRequest());
        verifyNoInteractions(listProducts, getRelatedProducts);
    }

    @Test
    void unknownProductReturnsProblemDetail404() throws Exception {
        when(getProductBySlug.getBySlug("nada")).thenThrow(new ProductNotFoundException("nada"));

        mvc.perform(get(PRODUCTS + "/nada"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Producto no encontrado"))
                .andExpect(jsonPath("$.detail").value("No existe un producto con el slug 'nada'"))
                .andExpect(jsonPath("$.instance").value("/api/v1/products/nada"));
    }

    @Test
    void unexpectedErrorsReturnGeneric500WithoutLeakingDetails() throws Exception {
        when(getProductBySlug.getBySlug("boom")).thenThrow(new IllegalStateException("password=secreto"));

        mvc.perform(get(PRODUCTS + "/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("secreto"))))
                .andExpect(jsonPath("$.title").value("Error interno"));
    }

    @Test
    void relatedReturnsAListUsingDefaultLimit() throws Exception {
        when(getRelatedProducts.getRelated("rosa-nocturna", 4)).thenReturn(List.of(cardigan()));

        mvc.perform(get(PRODUCTS + "/rosa-nocturna/related"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("cardigan-de-punto"));
    }

    @Test
    void categoriesAreListed() throws Exception {
        when(listCategories.list()).thenReturn(List.of(category("ropa")));

        mvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("ropa"))
                .andExpect(jsonPath("$[0].name").value("ROPA"));
    }

    @Test
    void anonymousWritesAndUnknownPathsAreRejectedWithProblemDetail401() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(PRODUCTS))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("application/problem+json")))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/admin")).andExpect(status().isUnauthorized());
    }
}
