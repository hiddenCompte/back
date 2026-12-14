
package com.example.shop.product;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Filtres de la liste des produits. Les filtres absents (null) sont simplement ignorés. */
final class ProductSpecifications {

    private ProductSpecifications() {}

    static Specification<Product> filter(UUID companyId, String q, UUID categoryId, Boolean active) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Obligatoire et toujours en premier : isolation entre boutiques
            predicates.add(cb.equal(root.get("companyId"), companyId));

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (q != null) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + q.toLowerCase(Locale.ROOT) + "%"));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
