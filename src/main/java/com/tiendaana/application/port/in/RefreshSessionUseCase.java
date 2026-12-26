package com.tiendaana.application.port.in;

import com.tiendaana.application.result.AuthSession;

public interface RefreshSessionUseCase {

    AuthSession refresh(String refreshToken);
}
