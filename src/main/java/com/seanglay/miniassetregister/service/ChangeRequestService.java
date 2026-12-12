package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.request.ChangeRequestReview;
import com.seanglay.miniassetregister.dto.request.ChangeRequestSearchRequest;
import com.seanglay.miniassetregister.dto.request.ChangeRequestSubmission;
import com.seanglay.miniassetregister.dto.response.ChangeRequestResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ChangeRequestService {

    ChangeRequestResponse get(UUID id, UUID scope);

    Page<ChangeRequestResponse> search(ChangeRequestSearchRequest request, UUID scope, Pageable pageable);

    ChangeRequestResponse submit(ChangeRequestSubmission submission, UUID institutionId, UUID userId);

    ChangeRequestResponse approve(UUID id, ChangeRequestReview review, UUID reviewerId);

    ChangeRequestResponse reject(UUID id, ChangeRequestReview review, UUID reviewerId);
}
