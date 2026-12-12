package com.seanglay.miniassetregister.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.seanglay.miniassetregister.mapper.UserMapper;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.service.AuditLogService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    @Mock
    private AuditLogService auditLog;

    @Mock
    private UserRepository users;

    private final PasswordEncoder passwordEncoder = new SecurityConfig().passwordEncoder();
    private final AdminBootstrapProperties properties = new AdminBootstrapProperties();

    @Test
    void createsTheFirstAdmin() {
        properties.setEmail("Admin@Example.com");
        properties.setPassword("correct horse battery");
        given(users.existsByRole(Role.ADMIN)).willReturn(false);
        given(users.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));

        run();

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(saved.getValue().getInstitution()).isNull();
        assertThat(passwordEncoder.matches("correct horse battery", saved.getValue().getPassword())).isTrue();
    }

    @Test
    void leavesAnExistingAdminAlone() {
        given(users.existsByRole(Role.ADMIN)).willReturn(true);

        run();

        verify(users, never()).save(any());
    }

    @Test
    void refusesToStartWithoutAnAdminOrItsSettings() {
        given(users.existsByRole(Role.ADMIN)).willReturn(false);

        assertThatThrownBy(this::run)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BOOTSTRAP_ADMIN_EMAIL");
        verify(users, never()).save(any());
    }

    private void run() {
        new AdminBootstrap(users, passwordEncoder, properties, Mappers.getMapper(UserMapper.class), auditLog)
                .run(new DefaultApplicationArguments());
    }
}
