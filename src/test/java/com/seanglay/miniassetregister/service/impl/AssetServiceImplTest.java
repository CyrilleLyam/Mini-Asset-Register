package com.seanglay.miniassetregister.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.seanglay.miniassetregister.dto.request.AssetRequest;
import com.seanglay.miniassetregister.dto.response.AssetResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.export.ExcelWriter;
import com.seanglay.miniassetregister.mapper.AssetMapper;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetCategory;
import com.seanglay.miniassetregister.model.AssetCondition;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.Currency;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.repository.AssetCategoryRepository;
import com.seanglay.miniassetregister.repository.AssetFileRepository;
import com.seanglay.miniassetregister.repository.AssetRepository;
import com.seanglay.miniassetregister.repository.ChangeRequestRepository;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.service.AssetService;
import com.seanglay.miniassetregister.service.AuditLogService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssetServiceImplTest {

    @Mock
    private AuditLogService auditLog;

    @Mock
    private AssetFileRepository files;

    @Mock
    private ChangeRequestRepository requests;

    @Mock
    private AssetRepository assets;

    @Mock
    private AssetCategoryRepository categories;

    @Mock
    private InstitutionRepository institutions;

    private final Institution institution = TestTokens.institution();
    private final AssetCategory category = new AssetCategory();
    private AssetService service;

    @BeforeEach
    void setUp() {
        category.setId(UUID.randomUUID());
        service = new AssetServiceImpl(assets, categories, institutions, Mappers.getMapper(AssetMapper.class),
                requests, auditLog, new ExcelWriter(),
                files);
    }

    @Test
    void createsInTheOfficersInstitutionWithAGeneratedCode() {
        UUID userId = UUID.randomUUID();
        given(categories.findById(category.getId())).willReturn(Optional.of(category));
        given(institutions.findById(institution.getId())).willReturn(Optional.of(institution));
        given(assets.nextCodeNumber()).willReturn(42L);
        given(assets.save(any(Asset.class))).willAnswer(invocation -> invocation.getArgument(0));

        AssetResponse response = service.create(request(AssetStatus.IN_USE), institution.getId(), userId);

        assertThat(response.getCode()).isEqualTo("AST-000042");
        assertThat(response.getInstitutionId()).isEqualTo(institution.getId());
        assertThat(response.getCategoryId()).isEqualTo(category.getId());
        assertThat(response.getCreatedBy()).isEqualTo(userId);
    }

    @Test
    void rejectsADisposedStatus() {
        assertRejected(ErrorCode.VALIDATION_FAILED,
                () -> service.create(request(AssetStatus.SOLD), institution.getId(), UUID.randomUUID()));
        verify(assets, never()).save(any());
    }

    @Test
    void rejectsALatitudeWithoutALongitude() {
        AssetRequest request = request(AssetStatus.IN_USE);
        request.setLatitude(BigDecimal.ONE);

        assertRejected(ErrorCode.VALIDATION_FAILED,
                () -> service.create(request, institution.getId(), UUID.randomUUID()));
        verify(assets, never()).save(any());
    }

    @Test
    void anotherInstitutionsAssetIsNotFound() {
        Asset asset = asset(AssetStatus.IN_USE);
        UUID other = UUID.randomUUID();

        assertThatThrownBy(() -> service.get(asset.getId(), other)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.update(asset.getId(), request(AssetStatus.IDLE), other))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(asset.getId(), other)).isInstanceOf(ResourceNotFoundException.class);
        verify(assets, never()).delete(any(Asset.class));
    }

    @Test
    void centralRolesReadAnyAsset() {
        Asset asset = asset(AssetStatus.IN_USE);

        assertThat(service.get(asset.getId(), null).getId()).isEqualTo(asset.getId());
    }

    @Test
    void aDisposedAssetCantBeChanged() {
        Asset asset = asset(AssetStatus.WRITTEN_OFF);

        assertRejected(ErrorCode.CONFLICT,
                () -> service.update(asset.getId(), request(AssetStatus.IDLE), institution.getId()));
        assertRejected(ErrorCode.CONFLICT, () -> service.delete(asset.getId(), institution.getId()));
    }

    @Test
    void anAssetWithRequestsCantBeDeleted() {
        Asset asset = asset(AssetStatus.IN_USE);
        given(requests.existsByAssetId(asset.getId())).willReturn(true);

        assertRejected(ErrorCode.CONFLICT, () -> service.delete(asset.getId(), institution.getId()));
        verify(assets, never()).delete(any(Asset.class));
    }

    @Test
    void recordsWhoseValuesChanged() {
        Asset asset = asset(AssetStatus.IN_USE);
        asset.setName("Old name");
        given(categories.findById(category.getId())).willReturn(Optional.of(category));
        given(assets.saveAndFlush(asset)).willReturn(asset);

        service.update(asset.getId(), request(AssetStatus.IDLE), institution.getId());

        ArgumentCaptor<Object> before = ArgumentCaptor.captor();
        ArgumentCaptor<Object> after = ArgumentCaptor.captor();
        verify(auditLog).record(eq(AuditAction.UPDATE), eq("assets"), eq(asset.getId()), before.capture(),
                after.capture());
        assertThat(((AssetResponse) before.getValue()).getName()).isEqualTo("Old name");
        assertThat(((AssetResponse) after.getValue()).getName()).isEqualTo("Pickup");
    }

    private Asset asset(AssetStatus status) {
        Asset asset = new Asset();
        asset.setId(UUID.randomUUID());
        asset.setInstitution(institution);
        asset.setCategory(category);
        asset.setStatus(status);
        lenient().when(assets.findById(asset.getId())).thenReturn(Optional.of(asset));
        lenient().when(assets.findForUpdate(asset.getId())).thenReturn(Optional.of(asset));
        return asset;
    }

    private AssetRequest request(AssetStatus status) {
        return new AssetRequest("Pickup", category.getId(), "Phnom Penh", null, null, LocalDate.of(2024, 1, 15),
                new BigDecimal("25000"), Currency.USD, AssetCondition.GOOD, status);
    }

    private static void assertRejected(ErrorCode code, Runnable call) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(GenericException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(code));
    }
}
