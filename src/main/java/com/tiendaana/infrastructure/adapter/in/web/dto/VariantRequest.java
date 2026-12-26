package com.tiendaana.infrastructure.adapter.in.web.dto;

import com.tiendaana.application.command.VariantCommand;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.domain.model.VariantKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Schema(description = "Variante de un producto en una solicitud de creación o edición")
public record VariantRequest(
        @Schema(description = "Id de una variante existente del mismo producto para conservarla; si se omite o no "
                + "pertenece al producto se crea una nueva", format = "uuid", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        UUID id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, allowableValues = {"size", "color", "volume"}, example = "volume")
        @NotBlank @Pattern(regexp = "size|color|volume", message = "kind debe ser size, color o volume") String kind,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "50 ml")
        @NotBlank @Size(max = Variant.MAX_LABEL_LENGTH) String label,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "8", minimum = "0") @NotNull @Min(0) Integer stock,
        @Schema(description = "Color #RRGGBB; solo para variantes de tipo color", example = "#d8c3a5",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "colorHex debe tener formato #RRGGBB") String colorHex,
        @Schema(description = "Diferencia respecto al precio base, en PEN (puede ser negativa)", example = "40.00",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Digits(integer = 8, fraction = 2) BigDecimal priceDelta) {

    VariantCommand toCommand() {
        return new VariantCommand(
                id, VariantKind.valueOf(kind.toUpperCase(Locale.ROOT)), label, stock, colorHex, priceDelta);
    }
}
