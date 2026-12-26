package com.tiendaana.infrastructure.adapter.in.web;

import com.tiendaana.application.query.ProductSort;
import java.util.Map;

final class CatalogApi {

    static final String BASE_PATH = "/api/v1";
    static final String ADMIN_PATH = BASE_PATH + "/admin";
    static final String DEFAULT_SORT = "relevance";
    static final String DEFAULT_PAGE = "1";
    static final String DEFAULT_PAGE_SIZE = "6";
    static final String DEFAULT_RELATED_LIMIT = "4";
    static final int MAX_RELATED_LIMIT = 12;
    static final int MAX_SEARCH_LENGTH = 100;
    static final int MAX_SLUG_LENGTH = 120;
    static final String SORT_PATTERN = "relevance|price-asc|price-desc|name-asc";

    private static final Map<String, ProductSort> SORTS = Map.of(
            "relevance", ProductSort.RELEVANCE,
            "price-asc", ProductSort.PRICE_ASC,
            "price-desc", ProductSort.PRICE_DESC,
            "name-asc", ProductSort.NAME_ASC);

    private CatalogApi() {
    }

    static ProductSort sortFrom(String value) {
        return SORTS.getOrDefault(value, ProductSort.RELEVANCE);
    }
}
