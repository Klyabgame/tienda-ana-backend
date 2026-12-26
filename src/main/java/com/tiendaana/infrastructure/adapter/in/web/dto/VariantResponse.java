package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Variante de un producto (talla, color o volumen)")
public record VariantResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Identificador único", format = "uuid",
                example = "0a5e5c64-5c1e-3f7e-8c64-0f8f1f0f9d2b") String id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Tipo de variante", allowableValues = {"size", "color", "volume"},
                example = "volume") String kind,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Etiqueta para mostrar", example = "50 ml") String label,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Unidades disponibles", example = "8", minimum = "0") int stock,
        @Schema(description = "Color en hexadecimal #RRGGBB; solo en variantes de tipo color",
                example = "#d8c3a5", pattern = "^#[0-9a-fA-F]{6}$", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        String colorHex,
        @Schema(description = "Diferencia de precio respecto al precio base del producto, en PEN",
                example = "40.00", requiredMode = Schema.RequiredMode.NOT_REQUIRED) BigDecimal priceDelta) {
}
