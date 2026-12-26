package com.tiendaana.infrastructure.adapter.in.web;

import static com.tiendaana.support.Fixtures.category;
import static com.tiendaana.support.Fixtures.product;
import static com.tiendaana.support.Fixtures.variant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiendaana.application.command.ProductCommand;
import com.tiendaana.application.command.RegisterUserCommand;
import com.tiendaana.application.port.in.GetCurrentUserUseCase;
import com.tiendaana.application.port.in.LoginUseCase;
import com.tiendaana.application.port.in.LogoutUseCase;
import com.tiendaana.application.port.in.ManageCategoriesUseCase;
import com.tiendaana.application.port.in.ManageProductsUseCase;
import com.tiendaana.application.port.in.RefreshSessionUseCase;
import com.tiendaana.application.port.in.RegisterUserUseCase;
import com.tiendaana.application.result.AccessToken;
import com.tiendaana.application.result.AuthSession;
import com.tiendaana.domain.exception.AuthenticationFailedException;
import com.tiendaana.domain.exception.CategoryNotFoundException;
import com.tiendaana.domain.exception.ConflictException;
import com.tiendaana.domain.exception.ProductNotFoundException;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Role;
import com.tiendaana.domain.model.User;
import com.tiendaana.infrastructure.adapter.in.web.dto.AuthResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.dto.CatalogResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.security.ProblemDetailSecurityHandler;
import com.tiendaana.infrastructure.config.JwtConfig;
import com.tiendaana.infrastructure.config.SecurityConfig;
import com.tiendaana.infrastructure.config.StorageConfig;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({ProductAdminController.class, CategoryAdminController.class, AuthController.class})
@Import({SecurityConfig.class, JwtConfig.class, StorageConfig.class, ProblemDetailSecurityHandler.class, GlobalExceptionHandler.class,
        CatalogResponseMapper.class, AuthResponseMapper.class})
@ActiveProfiles("local")
class AdminControllerTest {

    private static final String PRODUCTS = "/api/v1/admin/products";
    private static final String CATEGORIES = "/api/v1/admin/categories";
    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final User ANA = new User(
            UUID.fromString("11111111-1111-4111-8111-111111111111"), "ana@boutiqueana.com.pe", "Ana", "$hash",
            Role.ADMIN, true, NOW);

    private static final String VALID_PRODUCT = """
            {"slug":"rosa-nocturna","name":"Rosa Nocturna","description":"Floral","price":89.00,
             "categoryId":"%s","images":["/images/products/rosa-1.svg"],"featured":true,
             "variants":[{"kind":"volume","label":"50 ml","stock":8,"priceDelta":40.00},
                         {"kind":"color","label":"Rojo","stock":2,"colorHex":"#ff0000"}]}
            """.formatted(category("colonias").id());

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ManageProductsUseCase manageProducts;

    @MockitoBean
    private ManageCategoriesUseCase manageCategories;

    @MockitoBean
    private LoginUseCase loginUseCase;

    @MockitoBean
    private RefreshSessionUseCase refreshSession;

    @MockitoBean
    private LogoutUseCase logoutUseCase;

    @MockitoBean
    private RegisterUserUseCase registerUser;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    private static RequestPostProcessor role(String role) {
        return jwt().jwt(token -> token.subject(ANA.id().toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static AuthSession session() {
        return new AuthSession(ANA, new AccessToken("jwt-value", NOW.plusSeconds(900)), "refresh-value");
    }

    @Test
    void adminEndpointsRequireAuthentication() throws Exception {
        mvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(VALID_PRODUCT))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")));
        mvc.perform(delete(PRODUCTS + "/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
        mvc.perform(post(CATEGORIES).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(manageProducts, manageCategories);
    }

    @Test
    void invalidOrForgedBearerTokensAreRejected() throws Exception {
        mvc.perform(delete(PRODUCTS + "/" + UUID.randomUUID()).header("Authorization", "Bearer no.es.un.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownRolesAreForbidden() throws Exception {
        mvc.perform(delete(PRODUCTS + "/" + UUID.randomUUID()).with(role("CLIENTE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(manageProducts);
    }

    @Test
    void editorsAndAdminsCanCreateProducts() throws Exception {
        when(manageProducts.create(any())).thenReturn(product("rosa-nocturna", "colonias", variant("50 ml", 8)));

        for (String role : new String[] {"EDITOR", "ADMIN"}) {
            mvc.perform(post(PRODUCTS).with(role(role)).contentType(MediaType.APPLICATION_JSON).content(VALID_PRODUCT))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "/api/v1/products/rosa-nocturna"))
                    .andExpect(jsonPath("$.slug").value("rosa-nocturna"))
                    .andExpect(jsonPath("$.stock").value(8));
        }
    }

    @Test
    void createTranslatesTheBodyIntoTheCommand() throws Exception {
        when(manageProducts.create(any())).thenReturn(product("rosa-nocturna", "colonias"));

        mvc.perform(post(PRODUCTS).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON).content(VALID_PRODUCT))
                .andExpect(status().isCreated());

        ArgumentCaptor<ProductCommand> command = ArgumentCaptor.forClass(ProductCommand.class);
        verify(manageProducts).create(command.capture());
        assertThat(command.getValue().variants()).hasSize(2);
        assertThat(command.getValue().variants().getFirst().kind().name()).isEqualTo("VOLUME");
        assertThat(command.getValue().variants().getFirst().priceDelta()).isEqualByComparingTo("40.00");
        assertThat(command.getValue().variants().get(1).colorHex()).isEqualTo("#ff0000");
        assertThat(command.getValue().categoryId()).isEqualTo(category("colonias").id());
        assertThat(command.getValue().featured()).isTrue();
    }

    @Test
    void invalidProductBodiesListEveryFieldError() throws Exception {
        String invalid = """
                {"slug":"","name":" ","description":null,"price":-1,"categoryId":null,"images":[""],
                 "variants":[{"kind":"talla","label":"","stock":-1,"colorHex":"rojo"}]}
                """;

        mvc.perform(post(PRODUCTS).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errors", hasItem(containsString("slug:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("name:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("description:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("price:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("categoryId:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("featured:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("variants[0].kind:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("variants[0].stock:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("variants[0].colorHex:"))));
        verifyNoInteractions(manageProducts);
    }

    @Test
    void pricesWithMoreThanTwoDecimalsAreRejected() throws Exception {
        mvc.perform(post(PRODUCTS).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT.replace("89.00", "89.999")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem(containsString("price:"))));
    }

    @Test
    void malformedJsonIs400AndWrongMediaTypeIs415() throws Exception {
        mvc.perform(post(PRODUCTS).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON).content("{no-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Cuerpo inválido"));
        mvc.perform(post(PRODUCTS).with(role("EDITOR")).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void domainErrorsMapToTheirHttpStatus() throws Exception {
        UUID id = UUID.randomUUID();
        when(manageProducts.update(eq(id), any())).thenThrow(ProductNotFoundException.withId(id));
        mvc.perform(put(PRODUCTS + "/" + id).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Producto no encontrado"));

        when(manageProducts.create(any())).thenThrow(new ConflictException("Ya existe"));
        mvc.perform(post(PRODUCTS).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON).content(VALID_PRODUCT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mvc.perform(delete(PRODUCTS + "/no-es-uuid").with(role("EDITOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("id: valor inválido"));
    }

    @Test
    void deleteProductReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mvc.perform(delete(PRODUCTS + "/" + id).with(role("EDITOR"))).andExpect(status().isNoContent());

        verify(manageProducts).delete(id);
    }

    @Test
    void categoriesSupportCreateUpdateAndDelete() throws Exception {
        Category colonias = category("colonias");
        when(manageCategories.create(any())).thenReturn(colonias);
        when(manageCategories.update(eq(colonias.id()), any())).thenReturn(colonias);
        String body = "{\"slug\":\"colonias\",\"name\":\"Colonias\"}";

        mvc.perform(post(CATEGORIES).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("colonias"));
        mvc.perform(put(CATEGORIES + "/" + colonias.id()).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(colonias.id().toString()));
        mvc.perform(delete(CATEGORIES + "/" + colonias.id()).with(role("EDITOR")))
                .andExpect(status().isNoContent());
        verify(manageCategories).delete(colonias.id());
    }

    @Test
    void categoryErrorsMapToProblemDetails() throws Exception {
        UUID id = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new CategoryNotFoundException(id)).when(manageCategories).delete(id);
        mvc.perform(delete(CATEGORIES + "/" + id).with(role("EDITOR")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Categoría no encontrada"));

        mvc.perform(post(CATEGORIES).with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"\",\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginIsPublicAndReturnsTheSession() throws Exception {
        when(loginUseCase.login("ana@boutiqueana.com.pe", "clave-larga-123")).thenReturn(session());

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@boutiqueana.com.pe\",\"password\":\"clave-larga-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").value("jwt-value"))
                .andExpect(jsonPath("$.accessTokenExpiresAt").value("2026-06-01T10:15:00Z"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-value"))
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void wrongCredentialsAre401WithoutSayingWhichFieldFailed() throws Exception {
        when(loginUseCase.login(any(), any())).thenThrow(new AuthenticationFailedException("Credenciales inválidas"));

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@b.co\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.detail").value("Credenciales inválidas"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshAndLogoutArePublicAndUseTheRefreshToken() throws Exception {
        when(refreshSession.refresh("viejo")).thenReturn(session());

        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"viejo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").value("refresh-value"));
        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"viejo\"}"))
                .andExpect(status().isNoContent());
        verify(logoutUseCase).logout("viejo");
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerIsOnlyForAdmins() throws Exception {
        String body = """
                {"email":"nuevo@b.co","fullName":"Nuevo","password":"clave-larga-123","role":"EDITOR"}
                """;
        when(registerUser.register(any())).thenReturn(
                new User(UUID.randomUUID(), "nuevo@b.co", "Nuevo", "$h", Role.EDITOR, true, NOW));

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/register").with(role("EDITOR")).contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
        verifyNoInteractions(registerUser);

        mvc.perform(post("/api/v1/auth/register").with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("nuevo@b.co"))
                .andExpect(jsonPath("$.role").value("EDITOR"));
        ArgumentCaptor<RegisterUserCommand> command = ArgumentCaptor.forClass(RegisterUserCommand.class);
        verify(registerUser).register(command.capture());
        assertThat(command.getValue().role()).isEqualTo(Role.EDITOR);
        assertThat(command.getValue().toString()).doesNotContain("clave-larga-123");
    }

    @Test
    void registerValidatesTheBody() throws Exception {
        mvc.perform(post("/api/v1/auth/register").with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"no-es-correo\",\"fullName\":\"\",\"password\":\"corta\",\"role\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem(containsString("email:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("password:"))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("role:"))));
    }

    @Test
    void meReturnsTheTokenOwnerAndRequiresAuthentication() throws Exception {
        when(getCurrentUser.getById(ANA.id())).thenReturn(ANA);

        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").with(role("EDITOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@boutiqueana.com.pe"))
                .andExpect(jsonPath("$.id").value(ANA.id().toString()));
    }
}
