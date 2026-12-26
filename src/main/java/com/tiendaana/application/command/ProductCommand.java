package com.tiendaana.application.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductCommand(
        String slug,
        String name,
        String description,
        BigDecimal price,
        UUID categoryId,
        List<String> images,
        List<VariantCommand> variants,
        boolean featured) {
}
