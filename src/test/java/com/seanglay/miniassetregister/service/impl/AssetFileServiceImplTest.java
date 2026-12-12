package com.seanglay.miniassetregister.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.seanglay.miniassetregister.dto.response.AssetFileResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.AssetFileMapper;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetFile;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.model.FileType;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.repository.AssetFileRepository;
import com.seanglay.miniassetregister.repository.AssetRepository;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.service.AssetFileService;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.storage.FileStorage;
import com.seanglay.miniassetregister.storage.FileStorageProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssetFileServiceImplTest {

    private static final byte[] PDF = "%PDF-1.7 demo".getBytes(StandardCharsets.US_ASCII);

    @TempDir
    private Path directory;

    @Mock
    private AssetFileRepository files;

    @Mock
    private AssetRepository assets;

    @Mock
    private AuditLogService auditLog;

    private final Institution institution = TestTokens.institution();
    private final Asset asset = new Asset();
    private AssetFileService service;

    @BeforeEach
    void setUp() {
        asset.setId(UUID.randomUUID());
        asset.setInstitution(institution);
        asset.setStatus(AssetStatus.IN_USE);
        FileStorageProperties properties = new FileStorageProperties();
        properties.setDirectory(directory);
        service = new AssetFileServiceImpl(files, assets, new FileStorage(properties),
                Mappers.getMapper(AssetFileMapper.class), auditLog);
    }

    @Test
    void storesTheFileUnderAGeneratedName() throws IOException {
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));
        given(files.save(any(AssetFile.class))).willAnswer(invocation -> invocation.getArgument(0));

        AssetFileResponse response = service.upload(asset.getId(), "../../deed.pdf", PDF, institution.getId(),
                UUID.randomUUID());

        assertThat(response.getFileName()).isEqualTo("deed.pdf");
        assertThat(response.getFileType()).isEqualTo(FileType.PDF);
        assertThat(response.getSizeBytes()).isEqualTo(PDF.length);
        try (var stored = Files.list(directory)) {
            assertThat(stored).singleElement()
                    .satisfies(path -> assertThat(path.getFileName().toString()).endsWith(".pdf").isNotEqualTo("deed.pdf"));
        }
    }

    @Test
    void judgesTheTypeByContentNotName() {
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));

        assertThatThrownBy(() -> service.upload(asset.getId(), "photo.jpg", "<html>".getBytes(), institution.getId(),
                UUID.randomUUID()))
                .isInstanceOfSatisfying(GenericException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        verifyNoInteractions(files);
    }

    @Test
    void anotherInstitutionsAssetIsNotFound() {
        given(assets.findById(asset.getId())).willReturn(Optional.of(asset));

        assertThatThrownBy(() -> service.list(asset.getId(), UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(files);
    }
}
