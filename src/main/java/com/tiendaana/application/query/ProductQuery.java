package com.tiendaana.application.query;

public record ProductQuery(String search, String categorySlug, ProductSort sort, int page, int pageSize) {

    public static final int DEFAULT_PAGE_SIZE = 6;
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 50;
    public static final int FIRST_PAGE = 1;

    public ProductQuery {
        sort = sort == null ? ProductSort.RELEVANCE : sort;
        page = Math.max(FIRST_PAGE, page);
        pageSize = Math.clamp(pageSize, MIN_PAGE_SIZE, MAX_PAGE_SIZE);
    }
}
