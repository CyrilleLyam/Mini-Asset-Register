package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.ChangeRequestReview;
import com.seanglay.miniassetregister.dto.request.ChangeRequestSearchRequest;
import com.seanglay.miniassetregister.dto.request.ChangeRequestSubmission;
import com.seanglay.miniassetregister.dto.response.AssetResponse;
import com.seanglay.miniassetregister.dto.response.ChangeRequestResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.AssetMapper;
import com.seanglay.miniassetregister.mapper.ChangeRequestMapper;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.ChangeRequest;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.model.RequestStatus;
import com.seanglay.miniassetregister.model.RequestType;
import com.seanglay.miniassetregister.repository.AssetRepository;
import com.seanglay.miniassetregister.repository.ChangeRequestRepository;
import com.seanglay.miniassetregister.repository.Filters;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.service.ChangeRequestService;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChangeRequestServiceImpl implements ChangeRequestService {

    private static final String TABLE = "asset_requests";
    private static final String ASSET_TABLE = "assets";

    private final ChangeRequestRepository requests;
    private final AssetRepository assets;
    private final InstitutionRepository institutions;
    private final ChangeRequestMapper mapper;
    private final AssetMapper assetMapper;
    private final AuditLogService auditLog;
    private final Clock clock;

    @Override
    public ChangeRequestResponse get(UUID id, UUID scope) {
        return requests.findById(id)
                .filter(request -> scope == null || request.getFromInstitution().getId().equals(scope))
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Request", id));
    }

    @Override
    public Page<ChangeRequestResponse> search(ChangeRequestSearchRequest request, UUID scope, Pageable pageable) {
        Specification<ChangeRequest> filter = Specification.allOf(
                Filters.equalTo("fromInstitution.id", scope),
                Filters.equalTo("asset.id", request.getAssetId()),
                Filters.equalTo("type", request.getType()),
                Filters.equalTo("status", request.getStatus()));
        return requests.findAll(filter, pageable).map(mapper::toResponse);
    }

    @Override
    @Transactional
    public ChangeRequestResponse submit(ChangeRequestSubmission submission, UUID institutionId, UUID userId) {
        Asset asset = assets.findForUpdate(submission.getAssetId())
                .filter(found -> found.getInstitution().getId().equals(institutionId))
                .orElseThrow(() -> new ResourceNotFoundException("Asset", submission.getAssetId()));
        if (asset.getStatus().isDisposed()) {
            throw new GenericException(ErrorCode.CONFLICT, "The asset is already disposed of");
        }
        if (requests.existsByAssetIdAndStatus(asset.getId(), RequestStatus.PENDING)) {
            throw new GenericException(ErrorCode.CONFLICT, "The asset already has a pending request");
        }
        ChangeRequest request = new ChangeRequest();
        request.setAsset(asset);
        request.setType(submission.getType());
        request.setFromInstitution(asset.getInstitution());
        applyTarget(request, submission);
        request.setReason(submission.getReason().trim());
        request.setStatus(RequestStatus.PENDING);
        request.setRequestedBy(userId);
        ChangeRequestResponse created = mapper.toResponse(requests.save(request));
        auditLog.record(AuditAction.CREATE, TABLE, created.getId(), null, created);
        return created;
    }

    @Override
    @Transactional
    public ChangeRequestResponse approve(UUID id, ChangeRequestReview review, UUID reviewerId) {
        ChangeRequest request = findPending(id);
        applyToAsset(request);
        return close(request, RequestStatus.APPROVED, AuditAction.APPROVE, review, reviewerId);
    }

    @Override
    @Transactional
    public ChangeRequestResponse reject(UUID id, ChangeRequestReview review, UUID reviewerId) {
        return close(findPending(id), RequestStatus.REJECTED, AuditAction.REJECT, review, reviewerId);
    }

    private void applyTarget(ChangeRequest request, ChangeRequestSubmission submission) {
        boolean transfer = submission.getType() == RequestType.TRANSFER;
        if (transfer != (submission.getToInstitutionId() != null)
                || transfer == (submission.getDisposalMethod() != null)) {
            throw new GenericException(ErrorCode.VALIDATION_FAILED,
                    "A transfer needs to_institution_id only, and a disposal needs disposal_method only");
        }
        if (!transfer) {
            request.setDisposalMethod(submission.getDisposalMethod());
            return;
        }
        UUID targetId = submission.getToInstitutionId();
        if (targetId.equals(request.getFromInstitution().getId())) {
            throw new GenericException(ErrorCode.VALIDATION_FAILED, "The asset already belongs to that institution");
        }
        Institution target = institutions.findById(targetId).orElseThrow(
                () -> new GenericException(ErrorCode.VALIDATION_FAILED, "Institution not found: " + targetId));
        request.setToInstitution(target);
    }

    private void applyToAsset(ChangeRequest request) {
        UUID assetId = request.getAsset().getId();
        Asset asset = assets.findForUpdate(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset", assetId));
        AssetResponse before = assetMapper.toResponse(asset);
        if (request.getType() == RequestType.TRANSFER) {
            asset.setInstitution(request.getToInstitution());
        } else {
            asset.setStatus(request.getDisposalMethod().resultingStatus());
        }
        AssetResponse after = assetMapper.toResponse(assets.saveAndFlush(asset));
        auditLog.record(AuditAction.UPDATE, ASSET_TABLE, assetId, before, after);
    }

    private ChangeRequestResponse close(ChangeRequest request, RequestStatus status, AuditAction action,
            ChangeRequestReview review, UUID reviewerId) {
        ChangeRequestResponse before = mapper.toResponse(request);
        request.setStatus(status);
        request.setReviewedBy(reviewerId);
        request.setReviewComment(review.getComment().trim());
        request.setReviewedAt(clock.instant());
        ChangeRequestResponse after = mapper.toResponse(requests.saveAndFlush(request));
        auditLog.record(action, TABLE, after.getId(), before, after);
        return after;
    }

    private ChangeRequest findPending(UUID id) {
        ChangeRequest request = requests.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Request", id));
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new GenericException(ErrorCode.CONFLICT, "The request has already been reviewed");
        }
        return request;
    }
}
