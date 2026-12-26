package com.tiendaana.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";
    private static final String API_VERSION = "1.0.0";

    @Bean
    OpenAPI tiendaAnaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Tienda Ana API")
                        .version(API_VERSION)
                        .description("API del catálogo de Tienda Ana (colonias, cremas y ropa). La consulta es pública; "
                                + "la administración (/api/v1/admin) y el registro de usuarios requieren un JWT "
                                + "obtenido en /api/v1/auth/login. No hay carrito ni pagos: los clientes contactan "
                                + "por WhatsApp. Precios en soles (PEN)."))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Desarrollo local"),
                        new Server().url("https://api.boutiqueana.com.pe").description("Producción")));
    }
}
