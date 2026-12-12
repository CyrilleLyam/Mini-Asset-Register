package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.InstitutionRequest;
import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.InstitutionMapper;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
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

    private final InstitutionRepository institutions;
    private final InstitutionMapper mapper;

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
        institution.setName(request.getName().trim());
        return mapper.toResponse(institutions.save(institution));
    }

    @Override
    @Transactional
    public InstitutionResponse update(UUID id, InstitutionRequest request) {
        Institution institution = find(id);
        String code = normalizeCode(request.getCode());
        if (institutions.existsByCodeAndIdNot(code, id)) {
            throw codeInUse(code);
        }
        institution.setCode(code);
        institution.setName(request.getName().trim());
        return mapper.toResponse(institutions.saveAndFlush(institution));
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
