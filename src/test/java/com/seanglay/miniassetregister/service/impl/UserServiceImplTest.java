package com.seanglay.miniassetregister.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.seanglay.miniassetregister.dto.request.CreateUserRequest;
import com.seanglay.miniassetregister.dto.request.UpdateUserRequest;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.UserMapper;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.security.SecurityConfig;
import com.seanglay.miniassetregister.security.TestTokens;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.service.UserService;
import java.util.Optional;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final String PASSWORD = "correct horse battery";

    @Mock
    private AuditLogService auditLog;

    @Mock
    private UserRepository users;

    @Mock
    private InstitutionRepository institutions;

    private final PasswordEncoder passwordEncoder = new SecurityConfig().passwordEncoder();
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(users, institutions, passwordEncoder, Mappers.getMapper(UserMapper.class),
                auditLog);
    }

    @Test
    void createsAnOfficerInTheirInstitutionWithAnArgon2idHash() {
        Institution institution = TestTokens.institution();
        given(institutions.findById(institution.getId())).willReturn(Optional.of(institution));
        given(users.save(any(User.class))).willAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });

        UserResponse response = service.create(
                new CreateUserRequest("Alice", "Officer@Example.com", PASSWORD, Role.INSTITUTION_OFFICER, institution.getId()));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("officer@example.com");
        assertThat(saved.getValue().getPassword()).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
        assertThat(passwordEncoder.matches(PASSWORD, saved.getValue().getPassword())).isTrue();
        assertThat(response.getRole()).isEqualTo(Role.INSTITUTION_OFFICER);
        assertThat(response.getInstitutionId()).isEqualTo(institution.getId());
    }

    @Test
    void officersNeedAnInstitution() {
        assertRejected(ErrorCode.VALIDATION_FAILED, () -> service.create(
                new CreateUserRequest("Alice", "officer@example.com", PASSWORD, Role.INSTITUTION_OFFICER, null)));
        verify(users, never()).save(any());
    }

    @Test
    void centralRolesHaveNoInstitution() {
        assertRejected(ErrorCode.VALIDATION_FAILED, () -> service.create(
                new CreateUserRequest("Alice", "approver@example.com", PASSWORD, Role.APPROVER, UUID.randomUUID())));
        verify(users, never()).save(any());
    }

    @Test
    void rejectsAnUnknownInstitution() {
        UUID unknown = UUID.randomUUID();
        given(institutions.findById(unknown)).willReturn(Optional.empty());

        assertRejected(ErrorCode.VALIDATION_FAILED, () -> service.create(
                new CreateUserRequest("Alice", "officer@example.com", PASSWORD, Role.INSTITUTION_OFFICER, unknown)));
    }

    @Test
    void rejectsAnEmailThatIsTaken() {
        given(users.existsByEmail("taken@example.com")).willReturn(true);

        assertRejected(ErrorCode.CONFLICT,
                () -> service.create(new CreateUserRequest("Alice", "Taken@Example.com", PASSWORD, Role.VIEWER, null)));
    }

    @Test
    void changesTheRole() {
        User user = TestTokens.user(Role.VIEWER);
        given(users.findById(user.getId())).willReturn(Optional.of(user));
        given(users.saveAndFlush(user)).willReturn(user);

        UserResponse response = service.update(user.getId(), new UpdateUserRequest("Alice", Role.APPROVER, null, true));

        assertThat(response.getRole()).isEqualTo(Role.APPROVER);
    }

    @Test
    void keepsTheLastAdmin() {
        User admin = TestTokens.user(Role.ADMIN);
        given(users.findById(admin.getId())).willReturn(Optional.of(admin));
        given(users.countByRoleAndActiveTrue(Role.ADMIN)).willReturn(1L);

        assertRejected(ErrorCode.CONFLICT,
                () -> service.update(admin.getId(), new UpdateUserRequest("Alice", Role.VIEWER, null, true)));
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void keepsTheLastActiveAdminEnabled() {
        User admin = TestTokens.user(Role.ADMIN);
        given(users.findById(admin.getId())).willReturn(Optional.of(admin));
        given(users.countByRoleAndActiveTrue(Role.ADMIN)).willReturn(1L);

        assertRejected(ErrorCode.CONFLICT,
                () -> service.update(admin.getId(), new UpdateUserRequest("Alice", Role.ADMIN, null, false)));
        assertThat(admin.isActive()).isTrue();
    }

    @Test
    void unknownUserIsNotFound() {
        UUID id = UUID.randomUUID();
        given(users.findById(id)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    private static void assertRejected(ErrorCode code, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(GenericException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(code));
    }
}
