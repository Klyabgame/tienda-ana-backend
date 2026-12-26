package com.tiendaana.application.result;

import java.time.Instant;

public record AccessToken(String value, Instant expiresAt) {
}
