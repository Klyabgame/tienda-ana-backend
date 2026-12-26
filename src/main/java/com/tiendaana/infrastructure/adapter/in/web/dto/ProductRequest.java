package com.tiendaana.infrastructure.adapter.in.web.dto;

import com.tiendaana.application.command.ProductCommand;
import com.tiendaana.domain.model.Product;
import com.tiendaana.domain.model.Slug;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Datos completos de un producto para crearlo o reemplazarlo")
public record ProductRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Minúsculas, dígitos y guiones",
                example = "rosa-nocturna")
        @NotBlank @Size(max = Slug.MAX_LENGTH) String slug,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Rosa Nocturna")
        @NotBlank @Size(max = Product.MAX_NAME_LENGTH) String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Eau de parfum floral.")
        @NotNull @Size(max = Product.MAX_DESCRIPTION_LENGTH) String description,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Precio base en PEN, hasta 2 decimales",
                example = "89.00")
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Id de una categoría existente", format = "uuid")
        @NotNull UUID categoryId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED,
                description = "Rutas relativas (/...) o URLs https, en orden", example = "[\"/images/products/rosa-1.svg\"]")
        @NotNull @Size(max = Product.MAX_IMAGES) List<@NotBlank @Size(max = Product.MAX_IMAGE_LENGTH) String> images,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Reemplaza por completo las variantes")
        @NotNull @Size(max = Product.MAX_VARIANTS) List<@NotNull @Valid VariantRequest> variants,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "false") @NotNull Boolean featured) {

    public ProductCommand toCommand() {
        return new ProductCommand(slug, name, description, price, categoryId, images,
                variants.stream().map(VariantRequest::toCommand).toList(), featured);
    }
}
