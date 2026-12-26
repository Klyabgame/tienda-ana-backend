package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Producto del catálogo")
public record ProductResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Identificador único", format = "uuid",
                example = "3b241101-e2bb-4255-8caf-4136c566a962") String id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Identificador legible usado en URLs", example = "rosa-nocturna") String slug,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Nombre del producto", example = "Rosa Nocturna") String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Descripción del producto",
                example = "Eau de parfum floral con notas de rosa damascena y peonía.") String description,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Precio base en soles (PEN) con 2 decimales", example = "89.00") BigDecimal price,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CategoryResponse category,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Rutas relativas de las imágenes, ordenadas",
                example = "[\"/images/products/rosa-nocturna-1.svg\", \"/images/products/rosa-nocturna-2.svg\"]")
        List<String> images,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<VariantResponse> variants,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Suma del stock de todas sus variantes; 0 si no tiene", example = "12", minimum = "0")
        int stock,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Indica si es un producto destacado", example = "true") boolean featured,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Fecha de creación en UTC (ISO-8601)", format = "date-time",
                example = "2026-01-10T00:00:00Z") String createdAt) {
}
