package com.tiendaana.domain.model;

import java.util.UUID;
import java.util.regex.Pattern;

public record ProductImage(String path, UUID fileId) {

    public static final int MAX_PATH_LENGTH = 255;
    private static final Pattern PATH_FORMAT = Pattern.compile("https://\\S+|/(?!/)\\S*");

    public ProductImage {
        Guard.check((path == null) != (fileId == null), "La imagen debe tener una ruta o un archivo almacenado");
        Guard.check(path == null || isValidPath(path),
                "Las imágenes deben ser una ruta relativa (/...) o una URL https de hasta %d caracteres"
                        .formatted(MAX_PATH_LENGTH));
    }

    public static ProductImage ofPath(String path) {
        return new ProductImage(path, null);
    }

    public static ProductImage ofStoredFile(UUID fileId) {
        return new ProductImage(null, fileId);
    }

    private static boolean isValidPath(String path) {
        return path.length() <= MAX_PATH_LENGTH && PATH_FORMAT.matcher(path).matches();
    }
}
