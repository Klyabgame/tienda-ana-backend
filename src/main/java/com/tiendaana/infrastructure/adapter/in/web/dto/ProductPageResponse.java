package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Página de productos")
public record ProductPageResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ProductResponse> items,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Total de productos que cumplen el filtro", example = "12", minimum = "0") long total,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Página efectiva, tras acotarla a [1, totalPages]", example = "1", minimum = "1")
        int page,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Tamaño de página efectivo, tras acotarlo a [1, 50]", example = "6", minimum = "1",
                maximum = "50") int pageSize,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Total de páginas (mínimo 1)", example = "2", minimum = "1") int totalPages) {
}
