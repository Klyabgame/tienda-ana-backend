package com.tiendaana.infrastructure.adapter.out.storage;

import com.tiendaana.application.port.out.ImageUrlResolverPort;
import com.tiendaana.infrastructure.config.StorageProperties;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StoneStorageUrlResolver implements ImageUrlResolverPort {

    private final StorageProperties properties;

    @Override
    public String publicUrl(UUID fileId) {
        return properties.publicUrl(fileId);
    }

    @Override
    public Optional<UUID> fileIdOf(String url) {
        return properties.fileIdOf(url);
    }
}
