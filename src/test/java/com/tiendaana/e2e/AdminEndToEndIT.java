package com.tiendaana.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiendaana.support.PostgresContainerSupport;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class AdminEndToEndIT extends PostgresContainerSupport {

    private static final String ADMIN_EMAIL = "admin@tiendaana.local";
    private static final String ADMIN_PASSWORD = "AdminLocal-2026!";
    private static final String EDITOR_EMAIL = "e2e-editor@tiendaana.local";
    private static final String EDITOR_PASSWORD = "editor-clave-larga-1";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private JwtEncoder encoder;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from product where slug like 'e2e-%'");
        jdbc.update("delete from category where slug like 'e2e-%'");
        jdbc.update("delete from app_user where email like 'e2e-%'");
    }

    private JsonNode body(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("email", email, "password", password))));
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("refreshToken", refreshToken))));
    }

    private String adminToken() throws Exception {
        return body(login(ADMIN_EMAIL, ADMIN_PASSWORD).andExpect(status().isOk())).get("accessToken").asString();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private String categoryId(String slug) throws Exception {
        JsonNode categories = body(mvc.perform(get("/api/v1/categories")));
        for (JsonNode category : categories) {
            if (category.get("slug").asString().equals(slug)) {
                return category.get("id").asString();
            }
        }
        throw new AssertionError("categoría " + slug);
    }

    private String productJson(String slug, String categoryId, String variants) {
        return """
                {"slug":"%s","name":"Producto %s","description":"Descripción","price":59.90,"categoryId":"%s",
                 "images":["/images/products/%s-1.svg"],"featured":false,"variants":%s}
                """.formatted(slug, slug, categoryId, slug, variants);
    }

    @Test
    void theBootstrapAdminCanLoginAndSeesItsProfile() throws Exception {
        String token = adminToken();

        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ADMIN_EMAIL))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginFailuresAreIndistinguishable() throws Exception {
        String wrongPassword = body(login(ADMIN_EMAIL, "otra-clave-cualquiera")
                .andExpect(status().isUnauthorized())).get("detail").asString();
        String unknownUser = body(login("nadie@tiendaana.local", ADMIN_PASSWORD)
                .andExpect(status().isUnauthorized())).get("detail").asString();

        assertThat(wrongPassword).isEqualTo(unknownUser).isEqualTo("Credenciales inválidas");
    }

    @Test
    void refreshTokensRotateAndReuseRevokesTheSession() throws Exception {
        JsonNode first = body(login(ADMIN_EMAIL, ADMIN_PASSWORD).andExpect(status().isOk()));
        String firstRefresh = first.get("refreshToken").asString();

        JsonNode second = body(refresh(firstRefresh).andExpect(status().isOk()));
        String secondRefresh = second.get("refreshToken").asString();
        assertThat(secondRefresh).isNotEqualTo(firstRefresh);
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(second.get("accessToken").asString())))
                .andExpect(status().isOk());

        refresh(firstRefresh).andExpect(status().isUnauthorized());
        refresh(secondRefresh).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        String refreshToken = body(login(ADMIN_EMAIL, ADMIN_PASSWORD)).get("refreshToken").asString();

        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"%s\"}".formatted(refreshToken)))
                .andExpect(status().isNoContent());

        refresh(refreshToken).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"desconocido\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void anAdminRegistersAnEditorWhoCanManageTheCatalogButNotRegisterUsers() throws Exception {
        String admin = adminToken();
        mvc.perform(post("/api/v1/auth/register").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","fullName":"Editor E2E","password":"%s","role":"EDITOR"}
                                """.formatted(EDITOR_EMAIL.toUpperCase(), EDITOR_PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(EDITOR_EMAIL))
                .andExpect(jsonPath("$.role").value("EDITOR"));
        mvc.perform(post("/api/v1/auth/register").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","fullName":"Otro","password":"%s","role":"ADMIN"}
                                """.formatted(EDITOR_EMAIL, EDITOR_PASSWORD)))
                .andExpect(status().isConflict());

        String editor = body(login(EDITOR_EMAIL, EDITOR_PASSWORD).andExpect(status().isOk())).get("accessToken")
                .asString();

        mvc.perform(post("/api/v1/auth/register").header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"e2e-x@tiendaana.local","fullName":"X","password":"%s","role":"EDITOR"}
                                """.formatted(EDITOR_PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/admin/categories").header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"e2e-accesorios\",\"name\":\"Accesorios\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void productLifecycleIsVisibleThroughThePublicEndpoints() throws Exception {
        String token = adminToken();
        String ropa = categoryId("ropa");
        String variants = """
                [{"kind":"size","label":"S","stock":3},
                 {"kind":"color","label":"Rojo","stock":2,"colorHex":"#ff0000","priceDelta":5.00}]
                """;

        ResultActions created = mvc.perform(post("/api/v1/admin/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("e2e-vestido", ropa, variants)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/products/e2e-vestido"))
                .andExpect(jsonPath("$.stock").value(5))
                .andExpect(jsonPath("$.variants", hasSize(2)))
                .andExpect(jsonPath("$.variants[1].kind").value("color"));
        JsonNode product = body(created);
        String id = product.get("id").asString();
        String keptVariantId = product.get("variants").get(0).get("id").asString();
        assertThat(Instant.parse(product.get("createdAt").asString())).isBeforeOrEqualTo(Instant.now());

        mvc.perform(get("/api/v1/products/e2e-vestido"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.price").value(59.9));
        mvc.perform(get("/api/v1/products").param("search", "e2e-vestido"))
                .andExpect(jsonPath("$.total").value(1));

        String editedVariants = """
                [{"id":"%s","kind":"size","label":"S","stock":10}]
                """.formatted(keptVariantId);
        mvc.perform(put("/api/v1/admin/products/" + id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("e2e-vestido", ropa, editedVariants).replace("59.90", "75.00")
                                .replace("\"featured\":false", "\"featured\":true")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(75.0))
                .andExpect(jsonPath("$.featured").value(true))
                .andExpect(jsonPath("$.stock").value(10))
                .andExpect(jsonPath("$.variants", hasSize(1)))
                .andExpect(jsonPath("$.variants[0].id").value(keptVariantId))
                .andExpect(jsonPath("$.createdAt").value(product.get("createdAt").asString()));

        mvc.perform(delete("/api/v1/admin/products/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/products/e2e-vestido")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/admin/products/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void productWritesRejectDuplicatesUnknownCategoriesAndUnsafeImages() throws Exception {
        String token = adminToken();
        String ropa = categoryId("ropa");
        mvc.perform(post("/api/v1/admin/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("e2e-unico", ropa, "[]")))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/admin/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("e2e-unico", ropa, "[]")))
                .andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")));
        mvc.perform(post("/api/v1/admin/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("e2e-sin-categoria", UUID.randomUUID().toString(), "[]")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/admin/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("e2e-xss", ropa, "[]").replace("/images/products/e2e-xss-1.svg",
                                "javascript:alert(1)")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/admin/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("e2e-etiquetas", ropa,
                                "[{\"kind\":\"size\",\"label\":\"S\",\"stock\":1},{\"kind\":\"size\",\"label\":\"S\",\"stock\":2}]")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/products/e2e-sin-categoria")).andExpect(status().isNotFound());
    }

    @Test
    void categoriesCannotBeDeletedWhileTheyHaveProducts() throws Exception {
        String token = adminToken();
        JsonNode category = body(mvc.perform(post("/api/v1/admin/categories").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"e2e-joyas\",\"name\":\"Joyas\"}"))
                .andExpect(status().isCreated()));
        String id = category.get("id").asString();
        mvc.perform(post("/api/v1/admin/categories").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"e2e-joyas\",\"name\":\"Otra\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/admin/categories/" + id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"e2e-bisuteria\",\"name\":\"Bisutería\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Bisutería"));
        mvc.perform(post("/api/v1/admin/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("e2e-collar", id, "[]")))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/v1/admin/categories/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isConflict());

        String productId = body(mvc.perform(get("/api/v1/products/e2e-collar"))).get("id").asString();
        mvc.perform(delete("/api/v1/admin/products/" + productId).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/admin/categories/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/admin/categories/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void tokensThatAreExpiredForgedOrForTheWrongIssuerAreRejected() throws Exception {
        String valid = adminToken();
        String forged = valid.substring(0, valid.lastIndexOf('.') + 1) + "firma-falsa";
        String expired = encode("tienda-ana-api", Instant.now().minusSeconds(3600), Instant.now().minusSeconds(1800));
        String otherIssuer = encode("otro-emisor", Instant.now(), Instant.now().plusSeconds(600));

        for (String token : new String[] {forged, expired, otherIssuer, "basura"}) {
            mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(token)))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(valid))).andExpect(status().isOk());
    }

    @Test
    void aTokenWithoutPrivilegedRolesCannotUseTheAdminApi() throws Exception {
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("tienda-ana-api").subject(UUID.randomUUID().toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).claim("roles", java.util.List.of())
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mvc.perform(delete("/api/v1/admin/products/" + UUID.randomUUID()).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    private String encode(String issuer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(UUID.randomUUID().toString())
                .issuedAt(issuedAt).expiresAt(expiresAt).claim("roles", java.util.List.of("ADMIN")).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
