package com.tiendaana.application.port.in;

import com.tiendaana.domain.model.User;
import java.util.UUID;

public interface GetCurrentUserUseCase {

    User getById(UUID id);
}
