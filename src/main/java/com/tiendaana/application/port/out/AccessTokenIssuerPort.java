package com.tiendaana.application.port.out;

import com.tiendaana.application.result.AccessToken;
import com.tiendaana.domain.model.User;

public interface AccessTokenIssuerPort {

    AccessToken issue(User user);
}
