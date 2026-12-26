package com.tiendaana.infrastructure.adapter.out.persistence.entity;

import com.tiendaana.domain.model.VariantKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "variant")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VariantEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VariantKind kind;

    @Column(nullable = false)
    private String label;

    @Column(nullable = false)
    private int stock;

    @Column(name = "color_hex")
    private String colorHex;

    @Column(name = "price_delta")
    private BigDecimal priceDelta;

    @Column(name = "position", nullable = false)
    private int position;

    public VariantEntity(UUID id, ProductEntity product) {
        this.id = id;
        this.product = product;
    }

    public void update(
            VariantKind kind, String label, int stock, String colorHex, BigDecimal priceDelta, int position) {
        this.kind = kind;
        this.label = label;
        this.stock = stock;
        this.colorHex = colorHex;
        this.priceDelta = priceDelta;
        this.position = position;
    }
}
