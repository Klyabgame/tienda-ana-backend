package com.tiendaana.infrastructure.config;

import com.tiendaana.application.port.in.GetProductBySlugUseCase;
import com.tiendaana.application.port.in.GetRelatedProductsUseCase;
import com.tiendaana.application.port.in.ListCategoriesUseCase;
import com.tiendaana.application.port.in.ListProductsUseCase;
import com.tiendaana.application.port.out.CategoryRepositoryPort;
import com.tiendaana.application.port.out.ProductRepositoryPort;
import com.tiendaana.application.service.GetProductBySlugService;
import com.tiendaana.application.service.GetRelatedProductsService;
import com.tiendaana.application.service.ListCategoriesService;
import com.tiendaana.application.service.ListProductsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class UseCaseConfig {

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
}
