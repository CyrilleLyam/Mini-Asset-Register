package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.request.InstitutionRequest;
import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InstitutionService {

    InstitutionResponse get(UUID id);

    Page<InstitutionResponse> list(Pageable pageable);

    InstitutionResponse create(InstitutionRequest request);

    InstitutionResponse update(UUID id, InstitutionRequest request);
}
