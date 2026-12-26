package com.tiendaana.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

public record Product(
        UUID id,
        Slug slug,
        String name,
        String description,
        Money price,
        Category category,
        List<String> images,
        List<Variant> variants,
        boolean featured,
        Instant createdAt) {

    public static final int MAX_NAME_LENGTH = 160;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;
    public static final int MAX_IMAGES = 10;
    public static final int MAX_IMAGE_LENGTH = 255;
    public static final int MAX_VARIANTS = 50;
    private static final Pattern IMAGE_PATH = Pattern.compile("https://\\S+|/(?!/)\\S*");

    public Product {
        Guard.notNull(id, "El id del producto");
        Guard.notNull(slug, "El slug del producto");
        Guard.text(name, "El nombre del producto", MAX_NAME_LENGTH);
        Guard.notNull(description, "La descripción del producto");
        Guard.check(description.length() <= MAX_DESCRIPTION_LENGTH,
                "La descripción del producto no puede superar %d caracteres".formatted(MAX_DESCRIPTION_LENGTH));
        Guard.notNull(price, "El precio del producto");
        Guard.check(!price.isNegative(), "El precio del producto no puede ser negativo");
        Guard.notNull(category, "La categoría del producto");
        Guard.notNull(createdAt, "La fecha de creación del producto");
        images = List.copyOf(Guard.notNull(images, "Las imágenes del producto"));
        variants = List.copyOf(Guard.notNull(variants, "Las variantes del producto"));
        Guard.check(images.size() <= MAX_IMAGES, "El producto no puede tener más de %d imágenes".formatted(MAX_IMAGES));
        Guard.check(images.stream().allMatch(Product::isValidImage),
                "Las imágenes deben ser una ruta relativa (/...) o una URL https de hasta %d caracteres"
                        .formatted(MAX_IMAGE_LENGTH));
        Guard.check(variants.size() <= MAX_VARIANTS,
                "El producto no puede tener más de %d variantes".formatted(MAX_VARIANTS));
        Guard.check(variants.stream().map(Variant::id).distinct().count() == variants.size(),
                "Las variantes del producto no pueden repetir id");
        Guard.check(variants.stream().map(Variant::label).distinct().count() == variants.size(),
                "Las variantes del producto no pueden repetir etiqueta");
    }

    private static boolean isValidImage(String image) {
        return image != null && image.length() <= MAX_IMAGE_LENGTH && IMAGE_PATH.matcher(image).matches();
    }

    public int stock() {
        return variants.stream().mapToInt(Variant::stock).sum();
    }
}
