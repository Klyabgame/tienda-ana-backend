package com.tiendaana.application.command;

import com.tiendaana.domain.model.Role;

public record RegisterUserCommand(String email, String fullName, String password, Role role) {

    @Override
    public String toString() {
        return "RegisterUserCommand[email=%s, role=%s]".formatted(email, role);
    }
}
