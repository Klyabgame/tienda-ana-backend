package com.tiendaana.infrastructure.adapter.in.web;

import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

final class CatalogCaching {

    private static final CacheControl PUBLIC_CATALOG = CacheControl.maxAge(Duration.ofMinutes(5))
            .cachePublic()
            .staleWhileRevalidate(Duration.ofMinutes(1));

    private CatalogCaching() {
    }

    static <T> ResponseEntity<T> publicResponse(T body) {
        return ResponseEntity.ok().cacheControl(PUBLIC_CATALOG).body(body);
    }
}
