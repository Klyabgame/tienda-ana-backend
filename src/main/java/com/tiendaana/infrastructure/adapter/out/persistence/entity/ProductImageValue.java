package com.tiendaana.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductImageValue {

    @Column(name = "url")
    private String url;

    @Column(name = "file_id")
    private UUID fileId;

    public ProductImageValue(String url, UUID fileId) {
        this.url = url;
        this.fileId = fileId;
    }
}
