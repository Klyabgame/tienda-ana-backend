package com.tiendaana.infrastructure.config;

import com.tiendaana.application.port.in.GetCurrentUserUseCase;
import com.tiendaana.application.port.in.GetProductBySlugUseCase;
import com.tiendaana.application.port.in.GetRelatedProductsUseCase;
import com.tiendaana.application.port.in.ListCategoriesUseCase;
import com.tiendaana.application.port.in.ListProductsUseCase;
import com.tiendaana.application.port.in.LoginUseCase;
import com.tiendaana.application.port.in.LogoutUseCase;
import com.tiendaana.application.port.in.ManageCategoriesUseCase;
import com.tiendaana.application.port.in.ManageProductsUseCase;
import com.tiendaana.application.port.in.RefreshSessionUseCase;
import com.tiendaana.application.port.in.RegisterUserUseCase;
import com.tiendaana.application.port.in.UploadImageUseCase;
import com.tiendaana.application.port.out.AccessTokenIssuerPort;
import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.application.port.out.ImageOptimizerPort;
import com.tiendaana.application.port.out.ImageStoragePort;
import com.tiendaana.application.port.out.ImageUrlResolverPort;
import com.tiendaana.application.port.out.PasswordHasherPort;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.application.port.out.RefreshTokenRepositoryPort;
import com.tiendaana.application.port.out.UserRepositoryPort;
import com.tiendaana.application.service.GetCurrentUserService;
import com.tiendaana.application.service.GetProductBySlugService;
import com.tiendaana.application.service.GetRelatedProductsService;
import com.tiendaana.application.service.ListCategoriesService;
import com.tiendaana.application.service.ListProductsService;
import com.tiendaana.application.service.LoginService;
import com.tiendaana.application.service.LogoutService;
import com.tiendaana.application.service.ManageCategoriesService;
import com.tiendaana.application.service.ManageProductsService;
import com.tiendaana.application.service.RefreshSessionService;
import com.tiendaana.application.service.RegisterUserService;
import com.tiendaana.application.service.UploadImageService;
import java.time.Clock;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class UseCaseConfig {

    private static final Duration POSTGRES_TIMESTAMP_PRECISION = Duration.ofNanos(1_000);

    @Bean
    Clock clock() {
        return Clock.tick(Clock.systemUTC(), POSTGRES_TIMESTAMP_PRECISION);
    }

    @Bean
    ListProductsUseCase listProductsUseCase(ProductRepositoryPort products) {
        return new ListProductsService(products);
    }

    @Bean
    GetProductBySlugUseCase getProductBySlugUseCase(ProductRepositoryPort products) {
        return new GetProductBySlugService(products);
    }

    @Bean
    GetRelatedProductsUseCase getRelatedProductsUseCase(ProductRepositoryPort products) {
        return new GetRelatedProductsService(products);
    }

    @Bean
    ListCategoriesUseCase listCategoriesUseCase(CategoryRepositoryPort categories) {
        return new ListCategoriesService(categories);
    }

    @Bean
    ManageProductsUseCase manageProductsUseCase(
            ProductRepositoryPort products,
            CategoryRepositoryPort categories,
            ImageUrlResolverPort imageUrls,
            Clock clock) {
        return new ManageProductsService(products, categories, imageUrls, clock);
    }

    @Bean
    UploadImageUseCase uploadImageUseCase(ImageOptimizerPort optimizer, ImageStoragePort storage) {
        return new UploadImageService(optimizer, storage);
    }

    @Bean
    ManageCategoriesUseCase manageCategoriesUseCase(CategoryRepositoryPort categories) {
        return new ManageCategoriesService(categories);
    }

    @Bean
    LoginUseCase loginUseCase(
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher,
            AccessTokenIssuerPort accessTokens,
            RefreshTokenRepositoryPort refreshTokens,
            Clock clock,
            JwtProperties jwt) {
        return new LoginService(users, passwordHasher, accessTokens, refreshTokens, clock, jwt.refreshTokenTtl());
    }

    @Bean
    RefreshSessionUseCase refreshSessionUseCase(
            UserRepositoryPort users,
            RefreshTokenRepositoryPort refreshTokens,
            AccessTokenIssuerPort accessTokens,
            Clock clock,
            JwtProperties jwt) {
        return new RefreshSessionService(users, refreshTokens, accessTokens, clock, jwt.refreshTokenTtl());
    }

    @Bean
    LogoutUseCase logoutUseCase(RefreshTokenRepositoryPort refreshTokens, Clock clock) {
        return new LogoutService(refreshTokens, clock);
    }

    @Bean
    RegisterUserUseCase registerUserUseCase(UserRepositoryPort users, PasswordHasherPort passwordHasher, Clock clock) {
        return new RegisterUserService(users, passwordHasher, clock);
    }

    @Bean
    GetCurrentUserUseCase getCurrentUserUseCase(UserRepositoryPort users) {
        return new GetCurrentUserService(users);
    }
}
