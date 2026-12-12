package com.seanglay.miniassetregister.repository;

import jakarta.persistence.criteria.Path;
import org.springframework.data.jpa.domain.Specification;

public final class Filters {

    private Filters() {
    }

    public static <T> Specification<T> equalTo(String property, Object value) {
        if (value == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> {
            Path<?> path = root;
            for (String part : property.split("\\.")) {
                path = path.get(part);
            }
            return builder.equal(path, value);
        };
    }
}
