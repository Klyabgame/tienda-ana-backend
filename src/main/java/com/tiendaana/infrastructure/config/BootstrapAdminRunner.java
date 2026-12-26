package com.tiendaana.infrastructure.config;

import com.tiendaana.application.command.RegisterUserCommand;
import com.tiendaana.application.port.in.RegisterUserUseCase;
import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.domain.model.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class BootstrapAdminRunner implements ApplicationRunner {

    private static final String DEFAULT_FULL_NAME = "Administrador";

    private final BootstrapAdminProperties properties;
    private final UserRepositoryPort users;
    private final RegisterUserUseCase registerUser;

    @Override
    public void run(ApplicationArguments arguments) {
        if (!properties.isConfigured() || users.count() > 0) {
            return;
        }
        String fullName = properties.fullName() == null || properties.fullName().isBlank()
                ? DEFAULT_FULL_NAME
                : properties.fullName();
        registerUser.register(new RegisterUserCommand(properties.email(), fullName, properties.password(), Role.ADMIN));
        log.info("Se creó el administrador inicial {}", properties.email());
    }
}
