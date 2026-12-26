package com.tiendaana.application.port.in;

import com.tiendaana.application.command.UploadImageCommand;
import com.tiendaana.application.result.StoredImage;

public interface UploadImageUseCase {

    StoredImage upload(UploadImageCommand command);
}
