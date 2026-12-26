package com.tiendaana.infrastructure.adapter.out.persistence.repository;

import com.tiendaana.application.query.ProductFilter;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.ProductEntity;
import com.tiendaana.infrastructure.adapter.out.persistence.entity.VariantEntity;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class ProductSpecifications {

    private static final String UNACCENT = "unaccent";
    private static final char LIKE_ESCAPE = '\\';

    private ProductSpecifications() {
    }

    public static Specification<ProductEntity> matching(ProductFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.categorySlug() != null) {
                predicates.add(builder.equal(root.get("category").get("slug"), filter.categorySlug()));
            }
            if (filter.excludedSlug() != null) {
                predicates.add(builder.notEqual(root.get("slug"), filter.excludedSlug()));
            }
            filter.searchTerms().forEach(term -> predicates.add(containsTerm(root, query, builder, term)));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate containsTerm(
            Root<ProductEntity> root, CriteriaQuery<?> query, CriteriaBuilder builder, String term) {
        String pattern = "%" + escapeLike(term) + "%";
        return builder.or(
                like(builder, root.get("name"), pattern),
                like(builder, root.get("description"), pattern),
                like(builder, root.get("category").get("name"), pattern),
                builder.exists(variantLabelMatching(root, query, builder, pattern)));
    }

    private static Subquery<Integer> variantLabelMatching(
            Root<ProductEntity> root, CriteriaQuery<?> query, CriteriaBuilder builder, String pattern) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<VariantEntity> variant = subquery.from(VariantEntity.class);
        return subquery.select(builder.literal(1))
                .where(builder.equal(variant.get("product"), root), like(builder, variant.get("label"), pattern));
    }

    private static Predicate like(CriteriaBuilder builder, Expression<String> column, String pattern) {
        Expression<String> normalized = builder.function(UNACCENT, String.class, builder.lower(column));
        return builder.like(normalized, pattern, LIKE_ESCAPE);
    }

    private static String escapeLike(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
