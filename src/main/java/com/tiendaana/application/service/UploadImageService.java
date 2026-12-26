package com.tiendaana.application.service;

import com.tiendaana.application.command.UploadImageCommand;
import com.tiendaana.application.port.in.UploadImageUseCase;
import com.tiendaana.application.port.out.ImageOptimizerPort;
import com.tiendaana.application.port.out.ImageStoragePort;
import com.tiendaana.application.result.OptimizedImage;
import com.tiendaana.application.result.StoredImage;
import com.tiendaana.domain.exception.InvalidImageException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UploadImageService implements UploadImageUseCase {

    public static final int MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
    static final String PRODUCTS_FOLDER = "/product";

    private final ImageOptimizerPort optimizer;
    private final ImageStoragePort storage;

    @Override
    public StoredImage upload(UploadImageCommand command) {
        byte[] content = command.content();
        if (content == null || content.length == 0) {
            throw new InvalidImageException("El archivo está vacío");
        }
        if (content.length > MAX_UPLOAD_BYTES) {
            throw new InvalidImageException(
                    "El archivo supera el máximo de %d MB".formatted(MAX_UPLOAD_BYTES / (1024 * 1024)));
        }
        OptimizedImage image = optimizer.optimize(content);
        String filename = UUID.randomUUID() + "." + image.extension();
        return storage.upload(image.content(), filename, image.contentType(), PRODUCTS_FOLDER);
    }
}
