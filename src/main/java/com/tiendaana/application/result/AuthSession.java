package com.tiendaana.application.result;

import com.tiendaana.domain.model.User;

public record AuthSession(User user, AccessToken accessToken, String refreshToken) {

    @Override
    public String toString() {
        return "AuthSession[user=%s]".formatted(user);
    }
}
