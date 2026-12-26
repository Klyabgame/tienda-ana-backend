package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.application.port.in.GetProductBySlugUseCase;
import com.tiendaana.application.port.in.GetRelatedProductsUseCase;
import com.tiendaana.application.port.in.ListProductsUseCase;
import com.tiendaana.application.query.ProductQuery;
import com.tiendaana.infrastructure.adapter.in.web.dto.CatalogResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProblemDetailResponse;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProductPageResponse;
import com.tiendaana.infrastructure.adapter.in.web.dto.ProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(CatalogApi.BASE_PATH + "/products")
@Tag(name = "Productos", description = "Consulta pública del catálogo de productos")
@RequiredArgsConstructor
public class ProductController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final ListProductsUseCase listProducts;
    private final GetProductBySlugUseCase getProductBySlug;
    private final GetRelatedProductsUseCase getRelatedProducts;
    private final CatalogResponseMapper mapper;

    @GetMapping
    @Operation(summary = "Listar productos",
            description = "Lista paginada con búsqueda sin tildes ni mayúsculas (todos los términos deben aparecer en "
                    + "nombre, descripción, categoría o variantes), filtro por categoría y orden. Una categoría "
                    + "desconocida devuelve una lista vacía.")
    @ApiResponse(responseCode = "200", description = "Página de productos")
    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public ResponseEntity<ProductPageResponse> list(
            @Parameter(description = "Texto a buscar; se divide en términos y todos deben coincidir",
                    example = "rosa")
            @RequestParam(required = false) @Size(max = CatalogApi.MAX_SEARCH_LENGTH) String search,
            @Parameter(description = "Slug de la categoría", example = "colonias")
            @RequestParam(name = "categoria", required = false) @Size(max = CatalogApi.MAX_SLUG_LENGTH)
            String categoria,
            @Parameter(description = "Criterio de orden. `relevance`: destacados primero y luego nombre; "
                    + "`price-asc` y `price-desc` desempatan por nombre",
                    schema = @Schema(allowableValues = {"relevance", "price-asc", "price-desc", "name-asc"},
                            defaultValue = CatalogApi.DEFAULT_SORT))
            @RequestParam(name = "orden", defaultValue = CatalogApi.DEFAULT_SORT)
            @Pattern(regexp = CatalogApi.SORT_PATTERN, message = "orden debe ser relevance, price-asc, price-desc o name-asc")
            String orden,
            @Parameter(description = "Número de página, empezando en 1. Si excede el total se devuelve la última",
                    schema = @Schema(type = "integer", minimum = "1", defaultValue = CatalogApi.DEFAULT_PAGE))
            @RequestParam(name = "pagina", defaultValue = CatalogApi.DEFAULT_PAGE) @Min(1) int pagina,
            @Parameter(description = "Productos por página",
                    schema = @Schema(type = "integer", minimum = "1", maximum = "50",
                            defaultValue = CatalogApi.DEFAULT_PAGE_SIZE))
            @RequestParam(name = "tamanio", defaultValue = CatalogApi.DEFAULT_PAGE_SIZE)
            @Min(ProductQuery.MIN_PAGE_SIZE) @Max(ProductQuery.MAX_PAGE_SIZE) int tamanio) {
        ProductQuery query = new ProductQuery(search, categoria, CatalogApi.sortFrom(orden), pagina, tamanio);
        return CatalogCaching.publicResponse(mapper.toResponse(listProducts.list(query)));
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Obtener un producto por slug", description = "Devuelve el detalle completo del producto.")
    @ApiResponse(responseCode = "200", description = "Producto encontrado")
    @ApiResponse(responseCode = "404", description = "El producto no existe",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public ResponseEntity<ProductResponse> getBySlug(
            @Parameter(description = "Slug del producto", example = "rosa-nocturna") @PathVariable String slug) {
        return CatalogCaching.publicResponse(mapper.toResponse(getProductBySlug.getBySlug(slug)));
    }

    @GetMapping("/{slug}/related")
    @Operation(summary = "Productos relacionados",
            description = "Productos de la misma categoría, sin incluir el actual y con orden `relevance`. "
                    + "Devuelve una lista vacía si el slug no existe.")
    @ApiResponse(responseCode = "200", description = "Productos relacionados (posiblemente vacío)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    array = @ArraySchema(schema = @Schema(implementation = ProductResponse.class))))
    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetailResponse.class)))
    public ResponseEntity<List<ProductResponse>> getRelated(
            @Parameter(description = "Slug del producto de referencia", example = "rosa-nocturna")
            @PathVariable String slug,
            @Parameter(description = "Cantidad máxima de productos",
                    schema = @Schema(type = "integer", minimum = "1", maximum = "" + CatalogApi.MAX_RELATED_LIMIT,
                            defaultValue = CatalogApi.DEFAULT_RELATED_LIMIT))
            @RequestParam(defaultValue = CatalogApi.DEFAULT_RELATED_LIMIT) @Min(1) @Max(CatalogApi.MAX_RELATED_LIMIT)
            int limit) {
        return CatalogCaching.publicResponse(mapper.toResponse(getRelatedProducts.getRelated(slug, limit)));
    }
}
