package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.response.AssetFileResponse;
import com.seanglay.miniassetregister.dto.response.FileDownload;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.AssetFileMapper;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetFile;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.FileType;
import com.seanglay.miniassetregister.repository.AssetFileRepository;
import com.seanglay.miniassetregister.repository.AssetRepository;
import com.seanglay.miniassetregister.service.AssetFileService;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.storage.FileStorage;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssetFileServiceImpl implements AssetFileService {

    private static final String TABLE = "asset_files";
    private static final int MAX_NAME_LENGTH = 255;

    private final AssetFileRepository files;
    private final AssetRepository assets;
    private final FileStorage storage;
    private final AssetFileMapper mapper;
    private final AuditLogService auditLog;

    @Override
    public List<AssetFileResponse> list(UUID assetId, UUID scope) {
        requireVisible(assetId, scope);
        return files.findByAssetIdOrderByCreatedAt(assetId).stream().map(mapper::toResponse).toList();
    }

    @Override
    public FileDownload download(UUID assetId, UUID fileId, UUID scope) {
        requireVisible(assetId, scope);
        AssetFile file = find(assetId, fileId);
        return new FileDownload(file.getFileName(), file.getFileType().mediaType(), storage.load(file.getFilePath()));
    }

    @Override
    @Transactional
    public AssetFileResponse upload(UUID assetId, String fileName, byte[] content, UUID institutionId, UUID userId) {
        Asset asset = findEditableAsset(assetId, institutionId);
        FileType type = FileType.of(content).orElseThrow(
                () -> new GenericException(ErrorCode.VALIDATION_FAILED, "Only PDF and JPG files are accepted"));
        String path = UUID.randomUUID() + type.extension();
        AssetFile file = new AssetFile();
        file.setAsset(asset);
        file.setFileName(cleanName(fileName, type));
        file.setFilePath(path);
        file.setFileType(type);
        file.setSizeBytes(content.length);
        file.setUploadedBy(userId);
        storage.save(path, content);
        afterTransaction(TransactionSynchronization.STATUS_ROLLED_BACK, () -> storage.delete(path));
        AssetFileResponse created = mapper.toResponse(files.save(file));
        auditLog.record(AuditAction.CREATE, TABLE, created.getId(), null, created);
        return created;
    }

    @Override
    @Transactional
    public void delete(UUID assetId, UUID fileId, UUID institutionId) {
        findEditableAsset(assetId, institutionId);
        AssetFile file = find(assetId, fileId);
        AssetFileResponse before = mapper.toResponse(file);
        String path = file.getFilePath();
        files.delete(file);
        auditLog.record(AuditAction.DELETE, TABLE, fileId, before, null);
        afterTransaction(TransactionSynchronization.STATUS_COMMITTED, () -> storage.delete(path));
    }

    private void requireVisible(UUID assetId, UUID scope) {
        assets.findById(assetId)
                .filter(asset -> scope == null || asset.getInstitution().getId().equals(scope))
                .orElseThrow(() -> new ResourceNotFoundException("Asset", assetId));
    }

    private Asset findEditableAsset(UUID assetId, UUID institutionId) {
        Asset asset = assets.findForUpdate(assetId)
                .filter(found -> found.getInstitution().getId().equals(institutionId))
                .orElseThrow(() -> new ResourceNotFoundException("Asset", assetId));
        if (asset.getStatus().isDisposed()) {
            throw new GenericException(ErrorCode.CONFLICT, "A disposed asset can't be changed");
        }
        return asset;
    }

    private AssetFile find(UUID assetId, UUID fileId) {
        return files.findByIdAndAssetId(fileId, assetId)
                .orElseThrow(() -> new ResourceNotFoundException("File", fileId));
    }

    private static String cleanName(String fileName, FileType type) {
        String name = fileName == null ? "" : fileName.substring(
                Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
        name = name.replaceAll("\\p{Cntrl}", "").trim();
        if (name.isEmpty()) {
            return "file" + type.extension();
        }
        return name.length() > MAX_NAME_LENGTH ? name.substring(name.length() - MAX_NAME_LENGTH) : name;
    }

    private static void afterTransaction(int status, Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int completed) {
                if (completed == status) {
                    action.run();
                }
            }
        });
    }
}
