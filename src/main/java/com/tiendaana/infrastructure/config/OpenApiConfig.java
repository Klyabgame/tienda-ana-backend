package com.tiendaana.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    private static final String API_VERSION = "1.0.0";

    @Bean
    OpenAPI tiendaAnaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Tienda Ana API")
                        .version(API_VERSION)
                        .description("API pública de solo lectura del catálogo de Tienda Ana (colonias, cremas y "
                                + "ropa). No hay autenticación, carrito ni pagos: los clientes contactan por "
                                + "WhatsApp. Precios en soles (PEN)."))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Desarrollo local"),
                        new Server().url("https://api.boutiqueana.com.pe").description("Producción")));
    }
}
