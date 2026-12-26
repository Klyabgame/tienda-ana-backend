package com.tiendaana.infrastructure.adapter.in.web.dto;

import com.tiendaana.application.command.CategoryCommand;
import com.tiendaana.domain.model.Category;
import com.tiendaana.domain.model.Slug;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos de una categoría para crearla o reemplazarla")
public record CategoryRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Minúsculas, dígitos y guiones",
                example = "colonias")
        @NotBlank @Size(max = Slug.MAX_LENGTH) String slug,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Colonias")
        @NotBlank @Size(max = Category.MAX_NAME_LENGTH) String name) {

    public CategoryCommand toCommand() {
        return new CategoryCommand(slug, name);
    }
}
