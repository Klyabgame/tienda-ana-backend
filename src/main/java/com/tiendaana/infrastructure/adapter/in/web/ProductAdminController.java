package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.application.port.in.ManageProductsUseCase;
import com.tiendaana.infrastructure.adapter.in.web.dto.CatalogResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProblemDetailResponse;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProductRequest;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(CatalogApi.ADMIN_PATH + "/products")
@Tag(name = "Administración de productos", description = "Alta, edición y baja de productos (ADMIN o EDITOR)")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class ProductAdminController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final ManageProductsUseCase manageProducts;
    private final CatalogResponseMapper mapper;

    @PostMapping
    @Operation(summary = "Crear un producto",
            description = "Crea el producto con sus imágenes y variantes. Los ids de variante enviados se ignoran.")
    @ApiResponse(responseCode = "201", description = "Producto creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o categoría inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "409", description = "Ya existe un producto con ese slug",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = mapper.toResponse(manageProducts.create(request.toCommand()));
        return ResponseEntity.created(URI.create(CatalogApi.BASE_PATH + "/products/" + created.slug())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Reemplazar un producto",
            description = "Reemplaza todos los datos del producto. Las variantes que no se envíen se eliminan; las que "
                    + "lleven el id de una variante existente se conservan.")
    @ApiResponse(responseCode = "200", description = "Producto actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o categoría inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "404", description = "El producto no existe",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "409", description = "Ya existe otro producto con ese slug",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public ProductResponse update(
            @Parameter(description = "Id del producto", schema = @Schema(format = "uuid")) @PathVariable UUID id,
            @Valid @RequestBody ProductRequest request) {
        return mapper.toResponse(manageProducts.update(id, request.toCommand()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un producto", description = "Elimina el producto junto con sus imágenes y variantes.")
    @ApiResponse(responseCode = "204", description = "Producto eliminado")
    @ApiResponse(responseCode = "401", description = "Sin access token válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    @ApiResponse(responseCode = "404", description = "El producto no existe",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public void delete(@Parameter(description = "Id del producto", schema = @Schema(format = "uuid")) @PathVariable UUID id) {
        manageProducts.delete(id);
    }
}
