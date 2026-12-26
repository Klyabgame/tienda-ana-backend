package com.tiendaana.infrastructure.adapter.out.persistence.mapper;

import com.tiendaana.domain.model.RefreshToken;
import com.tiendaana.domain.model.User;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.RefreshTokenEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class AuthPersistenceMapper {

    public User toDomain(UserEntity entity) {
        return new User(
                entity.getId(),
                entity.getEmail(),
                entity.getFullName(),
                entity.getPasswordHash(),
                entity.getRole(),
                entity.isEnabled(),
                entity.getCreatedAt());
    }

    public UserEntity toEntity(User user) {
        return new UserEntity(
                user.id(), user.email(), user.fullName(), user.passwordHash(), user.role(), user.enabled(),
                user.createdAt());
    }

    public RefreshToken toDomain(RefreshTokenEntity entity) {
        return new RefreshToken(
                entity.getId(),
                entity.getUserId(),
                entity.getFamilyId(),
                entity.getTokenHash(),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getRevokedAt());
    }

    public RefreshTokenEntity toEntity(RefreshToken token) {
        return new RefreshTokenEntity(
                token.id(), token.userId(), token.familyId(), token.tokenHash(), token.createdAt(), token.expiresAt(),
                token.revokedAt());
    }
}
