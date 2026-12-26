package com.tiendaana.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Error según RFC 9457 (application/problem+json)")
public record ProblemDetailResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "about:blank") String type,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Producto no encontrado") String title,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "404") int status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "No existe un producto con el slug 'inexistente'") String detail,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "/api/v1/products/inexistente") String instance,
        @Schema(description = "Detalle por parámetro; solo en errores 400", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        List<String> errors) {
}
