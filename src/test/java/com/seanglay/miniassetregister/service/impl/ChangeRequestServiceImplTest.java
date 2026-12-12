package com.seanglay.miniassetregister.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.seanglay.miniassetregister.dto.request.ChangeRequestReview;
import com.seanglay.miniassetregister.dto.request.ChangeRequestSubmission;
import com.seanglay.miniassetregister.dto.response.ChangeRequestResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.AssetMapper;
import com.seanglay.miniassetregister.mapper.ChangeRequestMapper;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetCategory;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.ChangeRequest;
import com.seanglay.miniassetregister.model.DisposalMethod;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.model.RequestStatus;
import com.seanglay.miniassetregister.model.RequestType;
import com.seanglay.miniassetregister.repository.AssetRepository;
import com.seanglay.miniassetregister.repository.ChangeRequestRepository;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.service.ChangeRequestService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChangeRequestServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-13T00:00:00Z");

    @Mock
    private ChangeRequestRepository requests;

    @Mock
    private AssetRepository assets;

    @Mock
    private InstitutionRepository institutions;

    @Mock
    private AuditLogService auditLog;

    private final Institution owner = TestTokens.institution();
    private final Institution target = TestTokens.institution();
    private final Asset asset = new Asset();
    private ChangeRequestService service;

    @BeforeEach
    void setUp() {
        AssetCategory category = new AssetCategory();
        category.setId(UUID.randomUUID());
        asset.setId(UUID.randomUUID());
        asset.setInstitution(owner);
        asset.setCategory(category);
        asset.setStatus(AssetStatus.IN_USE);
        service = new ChangeRequestServiceImpl(requests, assets, institutions,
                Mappers.getMapper(ChangeRequestMapper.class), Mappers.getMapper(AssetMapper.class), auditLog,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void submitsAPendingTransfer() {
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));
        given(institutions.findById(target.getId())).willReturn(Optional.of(target));
        given(requests.save(any(ChangeRequest.class))).willAnswer(invocation -> invocation.getArgument(0));

        ChangeRequestResponse response = service.submit(transfer(target.getId()), owner.getId(), UUID.randomUUID());

        assertThat(response.getStatus()).isEqualTo(RequestStatus.PENDING);
        assertThat(response.getFromInstitutionId()).isEqualTo(owner.getId());
        assertThat(response.getToInstitutionId()).isEqualTo(target.getId());
        assertThat(asset.getInstitution()).isSameAs(owner);
    }

    @Test
    void allowsOnlyOnePendingRequest() {
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));
        given(requests.existsByAssetIdAndStatus(asset.getId(), RequestStatus.PENDING)).willReturn(true);

        assertRejected(ErrorCode.CONFLICT,
                () -> service.submit(transfer(target.getId()), owner.getId(), UUID.randomUUID()));
        verify(requests, never()).save(any());
    }

    @Test
    void anotherInstitutionsAssetIsNotFound() {
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));

        assertThatThrownBy(() -> service.submit(transfer(target.getId()), target.getId(), UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cantTransferToTheOwner() {
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));

        assertRejected(ErrorCode.VALIDATION_FAILED,
                () -> service.submit(transfer(owner.getId()), owner.getId(), UUID.randomUUID()));
    }

    @Test
    void approvingATransferMovesTheAsset() {
        ChangeRequest request = pending(RequestType.TRANSFER, null);
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));
        given(assets.saveAndFlush(asset)).willReturn(asset);
        given(requests.saveAndFlush(request)).willReturn(request);
        UUID approver = UUID.randomUUID();

        ChangeRequestResponse response = service.approve(request.getId(), new ChangeRequestReview("Agreed"), approver);

        assertThat(asset.getInstitution()).isSameAs(target);
        assertThat(response.getStatus()).isEqualTo(RequestStatus.APPROVED);
        assertThat(response.getReviewedBy()).isEqualTo(approver);
        assertThat(response.getReviewedAt()).isEqualTo(NOW);
        verify(auditLog).record(eq(AuditAction.UPDATE), eq("assets"), eq(asset.getId()), any(), any());
        verify(auditLog).record(eq(AuditAction.APPROVE), eq("asset_requests"), eq(request.getId()), any(), any());
    }

    @ParameterizedTest
    @CsvSource({"SALE,SOLD", "WRITE_OFF,WRITTEN_OFF", "DONATION,DONATED"})
    void approvingADisposalChangesTheStatus(DisposalMethod method, AssetStatus expected) {
        ChangeRequest request = pending(RequestType.DISPOSAL, method);
        given(assets.findForUpdate(asset.getId())).willReturn(Optional.of(asset));
        given(assets.saveAndFlush(asset)).willReturn(asset);
        given(requests.saveAndFlush(request)).willReturn(request);

        service.approve(request.getId(), new ChangeRequestReview("Agreed"), UUID.randomUUID());

        assertThat(asset.getStatus()).isEqualTo(expected);
    }

    @Test
    void rejectingLeavesTheAssetAlone() {
        ChangeRequest request = pending(RequestType.TRANSFER, null);
        given(requests.saveAndFlush(request)).willReturn(request);

        ChangeRequestResponse response = service.reject(request.getId(), new ChangeRequestReview("No"),
                UUID.randomUUID());

        assertThat(response.getStatus()).isEqualTo(RequestStatus.REJECTED);
        assertThat(asset.getInstitution()).isSameAs(owner);
        verify(assets, never()).saveAndFlush(any());
    }

    @Test
    void aRequestIsReviewedOnce() {
        ChangeRequest request = pending(RequestType.TRANSFER, null);
        request.setStatus(RequestStatus.REJECTED);

        assertRejected(ErrorCode.CONFLICT,
                () -> service.approve(request.getId(), new ChangeRequestReview("Agreed"), UUID.randomUUID()));
        assertThat(asset.getInstitution()).isSameAs(owner);
    }

    private ChangeRequest pending(RequestType type, DisposalMethod method) {
        ChangeRequest request = new ChangeRequest();
        request.setId(UUID.randomUUID());
        request.setAsset(asset);
        request.setType(type);
        request.setDisposalMethod(method);
        request.setFromInstitution(owner);
        request.setToInstitution(type == RequestType.TRANSFER ? target : null);
        request.setStatus(RequestStatus.PENDING);
        given(requests.findForUpdate(request.getId())).willReturn(Optional.of(request));
        return request;
    }

    private ChangeRequestSubmission transfer(UUID toInstitutionId) {
        return new ChangeRequestSubmission(asset.getId(), RequestType.TRANSFER, toInstitutionId, null, "Needed there");
    }

    private static void assertRejected(ErrorCode code, Runnable call) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(GenericException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(code));
    }
}
