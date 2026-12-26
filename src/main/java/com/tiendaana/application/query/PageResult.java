package com.tiendaana.application.query;

import java.util.List;

public record PageResult<T>(List<T> items, long total, int page, int pageSize, int totalPages) {

    public PageResult {
        items = List.copyOf(items);
    }

    public static <T> PageResult<T> of(List<T> items, long total, int page, int pageSize) {
        int totalPages = (int) Math.max(1, Math.ceilDiv(total, (long) pageSize));
        return new PageResult<>(items, total, page, pageSize, totalPages);
    }

    public boolean isBeyondLastPage() {
        return page > totalPages;
    }
}
