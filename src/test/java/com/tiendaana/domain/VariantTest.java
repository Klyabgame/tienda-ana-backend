package com.tiendaana.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.Money;
import com.tiendaana.domain.model.Variant;
import com.tiendaana.domain.model.VariantKind;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VariantTest {

    private static Variant variant(VariantKind kind, String label, int stock, String colorHex) {
        return new Variant(UUID.randomUUID(), kind, label, stock, colorHex, null);
    }

    @Test
    void acceptsColorVariantWithHex() {
        Variant variant = new Variant(UUID.randomUUID(), VariantKind.COLOR, "Arena", 3, "#d8c3a5", Money.of("5"));

        assertThat(variant.colorHex()).isEqualTo("#d8c3a5");
        assertThat(variant.priceDelta()).isEqualTo(Money.of("5.00"));
    }

    @Test
    void rejectsNegativeStock() {
        assertThatThrownBy(() -> variant(VariantKind.SIZE, "S", -1, null))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsBlankLabel() {
        assertThatThrownBy(() -> variant(VariantKind.SIZE, " ", 1, null))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsHexOnNonColorVariant() {
        assertThatThrownBy(() -> variant(VariantKind.SIZE, "S", 1, "#ffffff"))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsMalformedHex() {
        assertThatThrownBy(() -> variant(VariantKind.COLOR, "Rojo", 1, "rojo"))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsMissingKindAndId() {
        assertThatThrownBy(() -> new Variant(null, VariantKind.SIZE, "S", 1, null, null))
                .isInstanceOf(InvalidDomainValueException.class);
        assertThatThrownBy(() -> new Variant(UUID.randomUUID(), null, "S", 1, null, null))
                .isInstanceOf(InvalidDomainValueException.class);
    }
}
