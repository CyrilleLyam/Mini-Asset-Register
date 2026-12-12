package com.seanglay.miniassetregister.repository;

import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetStatus;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class AssetSpecifications {

    private static final char ESCAPE = '\\';

    private AssetSpecifications() {
    }

    public static Specification<Asset> codeOrNameContains(String text) {
        if (text == null || text.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_") + "%";
        return (root, query, builder) -> builder.or(
                builder.like(builder.lower(root.get("code")), pattern, ESCAPE),
                builder.like(builder.lower(root.get("name")), pattern, ESCAPE));
    }

    public static Specification<Asset> inCategory(UUID categoryId) {
        if (categoryId == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Asset> ownedBy(UUID institutionId) {
        if (institutionId == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("institution").get("id"), institutionId);
    }

    public static Specification<Asset> withStatus(AssetStatus status) {
        if (status == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }
}
