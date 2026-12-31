package com.jemari.request;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class RequestSpecifications {

    private RequestSpecifications() {
    }

    public static Specification<ServiceRequest> openRequestsFilter(
            String keyword,
            String category,
            BigDecimal budgetMin,
            BigDecimal budgetMax
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.isTrue(root.get("active")));
            predicates.add(cb.equal(root.get("status"), RequestStatus.OPEN));

            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                Predicate titleLike = cb.like(cb.lower(root.get("title")), pattern);
                Predicate descLike = cb.like(cb.lower(root.get("description")), pattern);
                predicates.add(cb.or(titleLike, descLike));
            }

            if (StringUtils.hasText(category)) {
                String catPattern = "%" + category.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("category")), catPattern));
            }

            if (budgetMin != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("budget"), budgetMin));
            }

            if (budgetMax != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("budget"), budgetMax));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
