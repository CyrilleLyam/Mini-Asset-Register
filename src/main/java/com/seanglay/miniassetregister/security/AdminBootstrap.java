package com.seanglay.miniassetregister.security;

import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AdminBootstrapProperties properties;

    @Override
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
        admin.setEmail(User.normalizeEmail(email));
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Created the first admin account: {}", admin.getEmail());
    }
}
