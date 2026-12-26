package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.application.port.in.ListCategoriesUseCase;
import com.tiendaana.infrastructure.adapter.in.web.dto.CatalogResponseMapper;
import com.tiendaana.infrastructure.adapter.in.web.dto.CategoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(CatalogApi.BASE_PATH + "/categories")
@Tag(name = "Categorías", description = "Consulta pública de las categorías del catálogo")
@RequiredArgsConstructor
public class CategoryController {

    private final ListCategoriesUseCase listCategories;
    private final CatalogResponseMapper mapper;

    @GetMapping
    @Operation(summary = "Listar categorías", description = "Devuelve todas las categorías ordenadas por nombre.")
    @ApiResponse(responseCode = "200", description = "Todas las categorías")
    public ResponseEntity<List<CategoryResponse>> list() {
        return CatalogCaching.publicResponse(mapper.toCategoryResponses(listCategories.list()));
    }
}
