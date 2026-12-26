package com.tiendaana.application.port.in;

import com.tiendaana.application.result.AuthSession;

public interface LoginUseCase {

    AuthSession login(String email, String password);
}
