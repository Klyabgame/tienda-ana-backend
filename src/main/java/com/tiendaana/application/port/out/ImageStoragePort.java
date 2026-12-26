package com.tiendaana.application.port.out;

import com.tiendaana.application.result.StoredImage;

public interface ImageStoragePort {

    StoredImage upload(byte[] content, String filename, String contentType, String folder);
}
