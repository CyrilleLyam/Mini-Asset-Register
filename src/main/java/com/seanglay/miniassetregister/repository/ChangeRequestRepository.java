package com.seanglay.miniassetregister.repository;

import com.seanglay.miniassetregister.model.ChangeRequest;
import com.seanglay.miniassetregister.model.RequestStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ChangeRequestRepository
        extends JpaRepository<ChangeRequest, UUID>, JpaSpecificationExecutor<ChangeRequest> {

    boolean existsByAssetId(UUID assetId);

    boolean existsByAssetIdAndStatus(UUID assetId, RequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ChangeRequest r where r.id = :id")
    Optional<ChangeRequest> findForUpdate(UUID id);
}
