package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.AssetRequest;
import com.seanglay.miniassetregister.dto.request.AssetSearchRequest;
import com.seanglay.miniassetregister.dto.response.AssetCategoryResponse;
import com.seanglay.miniassetregister.dto.response.AssetResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.export.ExcelWriter;
import com.seanglay.miniassetregister.export.Sheet;
import com.seanglay.miniassetregister.mapper.AssetMapper;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetCategory;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.repository.AssetCategoryRepository;
import com.seanglay.miniassetregister.repository.AssetFileRepository;
import com.seanglay.miniassetregister.repository.AssetRepository;
import com.seanglay.miniassetregister.repository.AssetSpecifications;
import com.seanglay.miniassetregister.repository.ChangeRequestRepository;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.service.AssetService;
import com.seanglay.miniassetregister.service.AuditLogService;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssetServiceImpl implements AssetService {

    private static final String TABLE = "assets";
    private static final List<String> HEADERS = List.of("Code", "Name", "Category", "Institution",
            "Institution (Khmer)", "Location", "Acquired on", "Value", "Currency", "Condition", "Status", "Latitude",
            "Longitude");

    private final AssetRepository assets;
    private final AssetCategoryRepository categories;
    private final InstitutionRepository institutions;
    private final AssetMapper mapper;
    private final ChangeRequestRepository requests;
    private final AuditLogService auditLog;
    private final ExcelWriter excel;
    private final AssetFileRepository files;

    @Override
    public List<AssetCategoryResponse> categories() {
        return categories.findAll(Sort.by("name")).stream().map(mapper::toResponse).toList();
    }

    @Override
    public AssetResponse get(UUID id, UUID scope) {
        return mapper.toResponse(find(id, scope));
    }

    @Override
    public Page<AssetResponse> search(AssetSearchRequest request, UUID scope, Pageable pageable) {
        return assets.findAll(filter(request, scope), pageable).map(mapper::toResponse);
    }

    @Override
    public byte[] export(AssetSearchRequest request, UUID scope) {
        List<List<Object>> rows = assets.findAll(filter(request, scope), Sort.by("code")).stream()
                .map(AssetServiceImpl::row)
                .toList();
        return excel.write(List.of(new Sheet("Assets", HEADERS, rows)));
    }

    @Override
    @Transactional
    public AssetResponse create(AssetRequest request, UUID institutionId, UUID userId) {
        Asset asset = new Asset();
        apply(asset, request);
        asset.setInstitution(findInstitution(institutionId));
        asset.setCreatedBy(userId);
        asset.setCode("AST-%06d".formatted(assets.nextCodeNumber()));
        AssetResponse created = mapper.toResponse(assets.save(asset));
        auditLog.record(AuditAction.CREATE, TABLE, created.getId(), null, created);
        return created;
    }

    @Override
    @Transactional
    public AssetResponse update(UUID id, AssetRequest request, UUID institutionId) {
        Asset asset = findEditable(id, institutionId);
        AssetResponse before = mapper.toResponse(asset);
        apply(asset, request);
        AssetResponse after = mapper.toResponse(assets.saveAndFlush(asset));
        auditLog.record(AuditAction.UPDATE, TABLE, id, before, after);
        return after;
    }

    @Override
    @Transactional
    public void delete(UUID id, UUID institutionId) {
        Asset asset = findEditable(id, institutionId);
        if (requests.existsByAssetId(id)) {
            throw new GenericException(ErrorCode.CONFLICT, "An asset with requests can't be deleted");
        }
        if (files.existsByAssetId(id)) {
            throw new GenericException(ErrorCode.CONFLICT, "Delete the asset's files first");
        }
        AssetResponse before = mapper.toResponse(asset);
        assets.delete(asset);
        auditLog.record(AuditAction.DELETE, TABLE, id, before, null);
    }

    private static Specification<Asset> filter(AssetSearchRequest request, UUID scope) {
        return Specification.allOf(
                AssetSpecifications.ownedBy(scope),
                AssetSpecifications.ownedBy(request.getInstitutionId()),
                AssetSpecifications.inCategory(request.getCategoryId()),
                AssetSpecifications.withStatus(request.getStatus()),
                AssetSpecifications.codeOrNameContains(request.getQ()));
    }

    private static List<Object> row(Asset asset) {
        return Arrays.asList(asset.getCode(), asset.getName(), asset.getCategory().getName(),
                asset.getInstitution().getNameEn(), asset.getInstitution().getNameKh(), asset.getLocation(),
                asset.getAcquiredOn(), asset.getValue(), asset.getCurrency(), asset.getCondition(), asset.getStatus(),
                asset.getLatitude(), asset.getLongitude());
    }

    private void apply(Asset asset, AssetRequest request) {
        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
            throw new GenericException(ErrorCode.VALIDATION_FAILED, "latitude and longitude must be given together");
        }
        if (request.getStatus().isDisposed()) {
            throw new GenericException(ErrorCode.VALIDATION_FAILED,
                    "An asset is disposed of through a disposal request");
        }
        asset.setName(request.getName().trim());
        asset.setCategory(findCategory(request.getCategoryId()));
        asset.setLocation(request.getLocation().trim());
        asset.setLatitude(request.getLatitude());
        asset.setLongitude(request.getLongitude());
        asset.setAcquiredOn(request.getAcquiredOn());
        asset.setValue(request.getValue());
        asset.setCurrency(request.getCurrency());
        asset.setCondition(request.getCondition());
        asset.setStatus(request.getStatus());
    }

    private Asset find(UUID id, UUID scope) {
        return assets.findById(id)
                .filter(asset -> scope == null || asset.getInstitution().getId().equals(scope))
                .orElseThrow(() -> new ResourceNotFoundException("Asset", id));
    }

    private Asset findEditable(UUID id, UUID institutionId) {
        Asset asset = assets.findForUpdate(id)
                .filter(found -> found.getInstitution().getId().equals(institutionId))
                .orElseThrow(() -> new ResourceNotFoundException("Asset", id));
        if (asset.getStatus().isDisposed()) {
            throw new GenericException(ErrorCode.CONFLICT, "A disposed asset can't be changed");
        }
        return asset;
    }

    private AssetCategory findCategory(UUID id) {
        return categories.findById(id).orElseThrow(
                () -> new GenericException(ErrorCode.VALIDATION_FAILED, "Category not found: " + id));
    }

    private Institution findInstitution(UUID id) {
        return institutions.findById(id).orElseThrow(
                () -> new GenericException(ErrorCode.VALIDATION_FAILED, "Institution not found: " + id));
    }
}
