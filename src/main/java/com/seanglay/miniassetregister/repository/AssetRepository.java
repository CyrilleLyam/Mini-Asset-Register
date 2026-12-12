package com.seanglay.miniassetregister.repository;

import com.seanglay.miniassetregister.model.Asset;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AssetRepository extends JpaRepository<Asset, UUID>, JpaSpecificationExecutor<Asset> {

    @Override
    @EntityGraph(attributePaths = {"category", "institution"})
    List<Asset> findAll(Specification<Asset> filter, Sort sort);

    @Query(value = "select nextval('asset_code_seq')", nativeQuery = true)
    long nextCodeNumber();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Asset a where a.id = :id")
    Optional<Asset> findForUpdate(UUID id);
}
