package com.seanglay.miniassetregister.security;

import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.mapper.UserMapper;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AdminBootstrapProperties properties;
    private final UserMapper mapper;
    private final AuditLogService auditLog;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        String email = properties.getEmail();
        String password = properties.getPassword();
        if (!StringUtils.hasText(email) || password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("No admin account exists. Set BOOTSTRAP_ADMIN_EMAIL and "
                    + "BOOTSTRAP_ADMIN_PASSWORD (at least " + MIN_PASSWORD_LENGTH + " characters) to create the first one.");
        }
        User admin = new User();
        admin.setName("Administrator");
        admin.setEmail(User.normalizeEmail(email));
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        UserResponse created = mapper.toResponse(users.save(admin));
        auditLog.record(AuditAction.CREATE, "users", created.getId(), null, created);
        log.info("Created the first admin account: {}", admin.getEmail());
    }
}
