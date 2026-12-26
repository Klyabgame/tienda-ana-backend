package com.tiendaana.application.port.in;

import com.tiendaana.application.command.RegisterUserCommand;
import com.tiendaana.domain.model.User;

public interface RegisterUserUseCase {

    User register(RegisterUserCommand command);
}
