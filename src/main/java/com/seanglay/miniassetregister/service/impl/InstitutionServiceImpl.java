package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.InstitutionRequest;
import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.InstitutionMapper;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.service.InstitutionService;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstitutionServiceImpl implements InstitutionService {

    private static final String TABLE = "institutions";

    private final InstitutionRepository institutions;
    private final InstitutionMapper mapper;
    private final AuditLogService auditLog;

    @Override
    public InstitutionResponse get(UUID id) {
        return mapper.toResponse(find(id));
    }

    @Override
    public Page<InstitutionResponse> list(Pageable pageable) {
        return institutions.findAll(pageable).map(mapper::toResponse);
    }

    @Override
    @Transactional
    public InstitutionResponse create(InstitutionRequest request) {
        String code = normalizeCode(request.getCode());
        if (institutions.existsByCode(code)) {
            throw codeInUse(code);
        }
        Institution institution = new Institution();
        institution.setCode(code);
        apply(institution, request);
        InstitutionResponse created = mapper.toResponse(institutions.save(institution));
        auditLog.record(AuditAction.CREATE, TABLE, created.getId(), null, created);
        return created;
    }

    @Override
    @Transactional
    public InstitutionResponse update(UUID id, InstitutionRequest request) {
        Institution institution = find(id);
        String code = normalizeCode(request.getCode());
        if (institutions.existsByCodeAndIdNot(code, id)) {
            throw codeInUse(code);
        }
        InstitutionResponse before = mapper.toResponse(institution);
        institution.setCode(code);
        apply(institution, request);
        InstitutionResponse after = mapper.toResponse(institutions.saveAndFlush(institution));
        auditLog.record(AuditAction.UPDATE, TABLE, id, before, after);
        return after;
    }

    private void apply(Institution institution, InstitutionRequest request) {
        institution.setNameKh(request.getNameKh().trim());
        institution.setNameEn(request.getNameEn().trim());
        institution.setType(request.getType());
        institution.setParent(findParent(institution.getId(), request.getParentId()));
    }

    private Institution findParent(UUID id, UUID parentId) {
        if (parentId == null) {
            return null;
        }
        Institution parent = institutions.findById(parentId).orElseThrow(
                () -> new GenericException(ErrorCode.VALIDATION_FAILED, "Parent institution not found: " + parentId));
        for (Institution ancestor = parent; ancestor != null; ancestor = ancestor.getParent()) {
            if (ancestor.getId().equals(id)) {
                throw new GenericException(ErrorCode.VALIDATION_FAILED,
                        "An institution can't be placed under itself");
            }
        }
        return parent;
    }

    private Institution find(UUID id) {
        return institutions.findById(id).orElseThrow(() -> new ResourceNotFoundException("Institution", id));
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static GenericException codeInUse(String code) {
        return new GenericException(ErrorCode.CONFLICT, "Institution code is already used: " + code);
    }
}
