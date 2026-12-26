package com.tiendaana.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface ImageUrlResolverPort {

    String publicUrl(UUID fileId);

    Optional<UUID> fileIdOf(String url);
}
