package com.tiendaana.application.service;

import com.tiendaana.application.port.in.GetCurrentUserUseCase;
import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.domain.exception.AuthenticationFailedException;
import com.tiendaana.domain.model.User;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetCurrentUserService implements GetCurrentUserUseCase {

    private final UserRepositoryPort users;

    @Override
    public User getById(UUID id) {
        return users.findById(id).filter(User::enabled)
                .orElseThrow(() -> new AuthenticationFailedException("El usuario ya no existe o está deshabilitado"));
    }
}
