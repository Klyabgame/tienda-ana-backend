package com.tiendaana.application.command;

import com.tiendaana.domain.model.VariantKind;
import java.math.BigDecimal;
import java.util.UUID;

public record VariantCommand(
        UUID id, VariantKind kind, String label, int stock, String colorHex, BigDecimal priceDelta) {
}
