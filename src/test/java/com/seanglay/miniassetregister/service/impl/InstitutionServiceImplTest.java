package com.seanglay.miniassetregister.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.seanglay.miniassetregister.dto.request.InstitutionRequest;
import com.seanglay.miniassetregister.dto.response.InstitutionResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.mapper.InstitutionMapper;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.service.InstitutionService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InstitutionServiceImplTest {

    @Mock
    private InstitutionRepository institutions;

    private InstitutionService service;

    @BeforeEach
    void setUp() {
        service = new InstitutionServiceImpl(institutions, Mappers.getMapper(InstitutionMapper.class));
    }

    @Test
    void createsWithATrimmedUpperCaseCode() {
        given(institutions.save(any(Institution.class))).willAnswer(invocation -> invocation.getArgument(0));

        InstitutionResponse response = service.create(new InstitutionRequest(" moe ", " Ministry of Education "));

        assertThat(response.getCode()).isEqualTo("MOE");
        assertThat(response.getName()).isEqualTo("Ministry of Education");
    }

    @Test
    void rejectsACodeThatIsTaken() {
        given(institutions.existsByCode("MOE")).willReturn(true);

        assertThatThrownBy(() -> service.create(new InstitutionRequest("moe", "Ministry of Education")))
                .isInstanceOfSatisfying(GenericException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        verify(institutions, never()).save(any());
    }

    @Test
    void rejectsTakingAnotherInstitutionsCode() {
        Institution institution = TestTokens.institution();
        given(institutions.findById(institution.getId())).willReturn(Optional.of(institution));
        given(institutions.existsByCodeAndIdNot("MOH", institution.getId())).willReturn(true);

        assertThatThrownBy(() -> service.update(institution.getId(), new InstitutionRequest("moh", "Ministry of Health")))
                .isInstanceOfSatisfying(GenericException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        assertThat(institution.getCode()).isEqualTo("MOE");
    }
}
