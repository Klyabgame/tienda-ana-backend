package com.tiendaana.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiendaana.support.PostgresContainerSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CatalogEndToEndIT extends PostgresContainerSupport {

    private static final String UUID_PATTERN =
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private static final String ALLOWED_ORIGIN = "http://localhost:4200";

    @Autowired
    private MockMvc mvc;

    @Test
    void categoriesEndpointReturnsTheThreeSeedCategories() throws Exception {
        mvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].slug", contains("colonias", "cremas", "ropa")))
                .andExpect(jsonPath("$[0].id", matchesPattern(UUID_PATTERN)))
                .andExpect(jsonPath("$[0].name").value("Colonias"));
    }

    @Test
    void productListUsesDefaultsAndReturnsTheFrontendShape() throws Exception {
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("public")))
                .andExpect(header().exists("ETag"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(jsonPath("$.total").value(12))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(6))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(6)))
                .andExpect(jsonPath("$.items[*].name", contains("Cardigan de Punto", "Crema Facial Vitamina C",
                        "Crema Hidratante de Aloe", "Rosa Nocturna", "Vainilla Dorada", "Vestido Floral Midi")))
                .andExpect(jsonPath("$.items[0].id", matchesPattern(UUID_PATTERN)))
                .andExpect(jsonPath("$.items[0].createdAt").value("2026-03-20T00:00:00Z"))
                .andExpect(jsonPath("$.items[0].featured").value(true))
                .andExpect(jsonPath("$.items[0].stock").value(5));
    }

    @Test
    void productListFiltersSortsAndClampsPagination() throws Exception {
        mvc.perform(get("/api/v1/products").param("categoria", "cremas").param("orden", "price-desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("crema-facial-vitamina-c",
                        "crema-corporal-karite", "crema-hidratante-de-aloe", "crema-de-manos-lavanda")))
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.totalPages").value(1));

        mvc.perform(get("/api/v1/products").param("search", "ÁMBAR").param("pagina", "9"))
                .andExpect(jsonPath("$.items[*].slug", contains("vainilla-dorada", "ambar-de-otono")))
                .andExpect(jsonPath("$.page").value(1));

        mvc.perform(get("/api/v1/products").param("pagina", "99").param("tamanio", "5"))
                .andExpect(jsonPath("$.page").value(3))
                .andExpect(jsonPath("$.pageSize").value(5))
                .andExpect(jsonPath("$.items", hasSize(2)));

        mvc.perform(get("/api/v1/products").param("categoria", "desconocida"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void productDetailExposesVariantsWithOptionalFieldsOmittedWhenNull() throws Exception {
        mvc.perform(get("/api/v1/products/cardigan-de-punto"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("cardigan-de-punto"))
                .andExpect(jsonPath("$.category.slug").value("ropa"))
                .andExpect(jsonPath("$.images", contains("/images/products/cardigan-de-punto-1.svg",
                        "/images/products/cardigan-de-punto-2.svg")))
                .andExpect(jsonPath("$.variants[*].label", contains("Arena", "Terracota", "Negro")))
                .andExpect(jsonPath("$.variants[0].kind").value("color"))
                .andExpect(jsonPath("$.variants[0].colorHex").value("#d8c3a5"))
                .andExpect(jsonPath("$.variants[0].priceDelta").doesNotExist())
                .andExpect(jsonPath("$.stock").value(5));

        mvc.perform(get("/api/v1/products/rosa-nocturna"))
                .andExpect(jsonPath("$.variants[0].colorHex").doesNotExist())
                .andExpect(jsonPath("$.variants[1].priceDelta").value(40.0))
                .andExpect(jsonPath("$.price").value(89.0));
    }

    @Test
    void unknownProductIs404ProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/products/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Producto no encontrado"));
    }

    @Test
    void relatedProductsShareTheCategoryAndExcludeTheCurrentOne() throws Exception {
        mvc.perform(get("/api/v1/products/falda-plisada/related"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug", contains("cardigan-de-punto", "vestido-floral-midi", "blusa-de-lino")));
        mvc.perform(get("/api/v1/products/falda-plisada/related").param("limit", "2"))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/v1/products/no-existe/related"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void etagAllowsConditionalRequests() throws Exception {
        MvcResult first = mvc.perform(get("/api/v1/categories")).andReturn();
        String etag = first.getResponse().getHeader("ETag");
        assertThat(etag).isNotBlank();

        mvc.perform(get("/api/v1/categories").header("If-None-Match", etag))
                .andExpect(status().isNotModified());
    }

    @Test
    void corsAllowsConfiguredOriginsAndTheMethodsTheAdminPanelNeeds() throws Exception {
        mvc.perform(options("/api/v1/products")
                        .header("Origin", ALLOWED_ORIGIN)
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ALLOWED_ORIGIN))
                .andExpect(header().string("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS"));
        mvc.perform(options("/api/v1/admin/products")
                        .header("Origin", ALLOWED_ORIGIN)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk());
        mvc.perform(options("/api/v1/products")
                        .header("Origin", ALLOWED_ORIGIN)
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isForbidden());
        mvc.perform(options("/api/v1/products")
                        .header("Origin", "https://malicioso.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/products").header("Origin", "https://malicioso.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void everythingExceptThePublicCatalogRequiresCredentials() throws Exception {
        mvc.perform(post("/api/v1/products")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/admin/products")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/products")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mvc.perform(get("/")).andExpect(status().isUnauthorized());
    }

    @Test
    void actuatorExposesOnlyHealthAndInfo() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(get("/actuator/info")).andExpect(status().isOk());
    }

    @Test
    void openApiDocumentDescribesTheContract() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Tienda Ana API"))
                .andExpect(jsonPath("$.servers", hasSize(2)))
                .andExpect(jsonPath("$.paths.keys()", containsInAnyOrder("/api/v1/products", "/api/v1/products/{slug}",
                        "/api/v1/products/{slug}/related", "/api/v1/categories", "/api/v1/admin/products",
                        "/api/v1/admin/products/{id}", "/api/v1/admin/categories", "/api/v1/admin/categories/{id}",
                        "/api/v1/admin/images",
                        "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/logout",
                        "/api/v1/auth/register", "/api/v1/auth/me")))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products'].post.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[*].name",
                        containsInAnyOrder("search", "categoria", "orden", "pagina", "tamanio")))
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[?(@.name=='orden')].schema.enum[*]",
                        contains("relevance", "price-asc", "price-desc", "name-asc")))
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[?(@.name=='tamanio')].schema.maximum")
                        .value(contains(50)))
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[?(@.name=='pagina')].schema.type")
                        .value(contains("integer")))
                .andExpect(jsonPath("$.paths['/api/v1/products/{slug}'].get.responses.keys()",
                        containsInAnyOrder("200", "404")))
                .andExpect(jsonPath("$.components.schemas.ProductResponse.properties.keys()",
                        containsInAnyOrder("id", "slug", "name", "description", "price", "category", "images",
                                "variants", "stock", "featured", "createdAt")))
                .andExpect(jsonPath("$.components.schemas.VariantResponse.properties.keys()",
                        containsInAnyOrder("id", "kind", "label", "stock", "colorHex", "priceDelta")))
                .andExpect(jsonPath("$.components.schemas.VariantResponse.required",
                        containsInAnyOrder("id", "kind", "label", "stock")))
                .andExpect(jsonPath("$.components.schemas.ProductPageResponse.properties.keys()",
                        containsInAnyOrder("items", "total", "page", "pageSize", "totalPages")));
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
    }
}
