package com.tiendaana.application.port.out;

import com.tiendaana.application.result.OptimizedImage;

public interface ImageOptimizerPort {

    /**
     * Valida el contenido real de la imagen y devuelve una versión reducida y recomprimida.
     *
     * @throws com.tiendaana.domain.exception.InvalidImageException si no es una imagen admitida o legible
     */
    OptimizedImage optimize(byte[] content);
}
