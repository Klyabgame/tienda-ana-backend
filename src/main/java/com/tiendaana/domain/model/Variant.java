package com.tiendaana.domain.model;

import java.util.UUID;
import java.util.regex.Pattern;

public record Variant(UUID id, VariantKind kind, String label, int stock, String colorHex, Money priceDelta) {

    public static final int MAX_LABEL_LENGTH = 60;
    private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    public Variant {
        Guard.notNull(id, "El id de la variante");
        Guard.notNull(kind, "El tipo de variante");
        Guard.text(label, "La etiqueta de la variante", MAX_LABEL_LENGTH);
        Guard.check(stock >= 0, "El stock de la variante no puede ser negativo");
        Guard.check(colorHex == null || (kind == VariantKind.COLOR && HEX_COLOR.matcher(colorHex).matches()),
                "colorHex solo aplica a variantes de color y debe tener formato #RRGGBB");
    }
}
