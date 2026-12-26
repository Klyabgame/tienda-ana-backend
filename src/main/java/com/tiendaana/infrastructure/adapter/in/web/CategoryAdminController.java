package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.application.port.in.ManageCategoriesUseCase;
import com.tiendaana.infrastructure.adapter.in.web.dto.CatalogResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.dto.CategoryRequest;
import com.tiendaana.infrastructure.adapter.in.web.dto.CategoryResponse;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProblemDetailResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(CatalogApi.ADMIN_PATH + "/categories")
@Tag(name = "Administración de categorías", description = "Alta, edición y baja de categorías (ADMIN o EDITOR)")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class CategoryAdminController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final ManageCategoriesUseCase manageCategories;
    private final CatalogResponseMapper mapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear una categoría")
    @ApiResponse(responseCode = "201", description = "Categoría creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "409", description = "Ya existe una categoría con ese slug",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        return mapper.toResponse(manageCategories.create(request.toCommand()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Reemplazar una categoría")
    @ApiResponse(responseCode = "200", description = "Categoría actualizada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "404", description = "La categoría no existe",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "409", description = "Ya existe otra categoría con ese slug",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public CategoryResponse update(
            @Parameter(description = "Id de la categoría", schema = @Schema(format = "uuid")) @PathVariable UUID id,
            @Valid @RequestBody CategoryRequest request) {
        return mapper.toResponse(manageCategories.update(id, request.toCommand()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una categoría", description = "Solo se puede eliminar una categoría sin productos.")
    @ApiResponse(responseCode = "204", description = "Categoría eliminada")
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "404", description = "La categoría no existe",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "409", description = "La categoría aún tiene productos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public void delete(@Parameter(description = "Id de la categoría", schema = @Schema(format = "uuid")) @PathVariable UUID id) {
        manageCategories.delete(id);
    }
}
